# Starts TravelBook for a local demo. Data is temporary: stop.ps1 erases it.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$services = [ordered]@{ 'booking-service'=8088; 'flight-service'=8083; 'hotel-service'=8084; 'car-service'=8085; 'payment-service'=8086; 'api-gateway'=8080 }

if (Test-Path "$PSScriptRoot\pids.txt") { throw 'Already started. Run stop.ps1 first.' }
foreach ($port in @(3307, 5672, 15672) + $services.Values) {
    if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) { throw "Port $port is already used. Close the program using it, then retry." }
}
$ErrorActionPreference = 'Continue'
docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker is not running. Open Docker Desktop, wait, then retry.' }

foreach ($s in $services.Keys) {
    if (-not (Test-Path "$root\$s\target\$s-1.0.0.jar")) {
        Write-Host "Building $s ..."
        Push-Location "$root\$s"; .\mvnw.cmd -q package -DskipTests; Pop-Location
        if ($LASTEXITCODE -ne 0) { throw "Build of $s failed." }
    }
}

Write-Host 'Starting MySQL and RabbitMQ ...'
docker run -d --rm --name travelbook-demo-mysql -e MYSQL_ROOT_PASSWORD=root123 -p 3307:3306 mysql:8.4 | Out-Null
docker run -d --rm --name travelbook-demo-rabbit -e RABBITMQ_DEFAULT_USER=travelbook -e RABBITMQ_DEFAULT_PASS=travelbook123 -p 5672:5672 -p 15672:15672 rabbitmq:4-management | Out-Null

$ready = $false
$auth = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('travelbook:travelbook123')) }
foreach ($i in 1..60) {
    docker exec travelbook-demo-mysql sh -c "mysql -h127.0.0.1 -uroot -proot123 -e 'select 1' >/dev/null 2>&1"
    $db = $LASTEXITCODE
    # Ask RabbitMQ over HTTP: running its command-line tools too early can crash its startup.
    $mq = $false
    try { Invoke-RestMethod 'http://localhost:15672/api/overview' -Headers $auth -TimeoutSec 3 | Out-Null; $mq = $true } catch {}
    if ($db -eq 0 -and $mq) { $ready = $true; break }
    Start-Sleep 3
}
if (-not $ready) { throw 'MySQL or RabbitMQ did not start. Run stop.ps1.' }
$create = (@('booking','flight','hotel','car','payment') | ForEach-Object { "create database if not exists db_$_;" }) -join ' '
docker exec travelbook-demo-mysql sh -c "mysql -h127.0.0.1 -uroot -proot123 -e '$create' 2>/dev/null"

New-Item -ItemType Directory -Force "$PSScriptRoot\logs" | Out-Null
foreach ($s in $services.Keys) {
    Write-Host "Starting $s ..."
    $javaArgs = @('-jar', "`"$root\$s\target\$s-1.0.0.jar`"")
    # The project has no SQL scripts yet, so the demo lets Hibernate create the tables.
    if ($s -ne 'api-gateway') { $javaArgs += @('--spring.jpa.hibernate.ddl-auto=update', '--spring.jpa.show-sql=false') }
    $p = Start-Process java -ArgumentList $javaArgs -PassThru -WindowStyle Hidden -RedirectStandardOutput "$PSScriptRoot\logs\$s.log" -RedirectStandardError "$PSScriptRoot\logs\$s.err"
    Add-Content "$PSScriptRoot\pids.txt" $p.Id
}
foreach ($s in $services.Keys) {
    $up = $false
    foreach ($i in 1..60) {
        try { if ((Invoke-RestMethod "http://localhost:$($services[$s])/actuator/health" -TimeoutSec 3).status -eq 'UP') { $up = $true; break } } catch {}
        Start-Sleep 2
    }
    if (-not $up) { throw "$s did not start. See demo\logs\$s.log, then run stop.ps1." }
    Write-Host "  $s is up"
}

Write-Host 'Adding a sample flight, hotel room and car ...'
function Send-Json($path, $body) { Invoke-RestMethod "http://localhost:8080$path" -Method Post -ContentType 'application/json' -Body ($body | ConvertTo-Json) }
$flight = Send-Json '/api/flights' @{ airline='TestAir'; flightNumber='TA1'; departureCity='Tunis'; destination='Paris'; departureDate='2027-07-01'; departureTime='10:00'; arrivalDate='2027-07-01'; arrivalTime='13:00'; totalSeats=200; price=100; currency='EUR' }
$hotel = Send-Json '/api/hotels' @{ name='Test Hotel'; city='Paris'; country='France'; stars=3 }
$car = Send-Json '/api/cars' @{ brand='Test'; model='Car'; category='eco'; city='Paris'; pricePerDay=40; currency='EUR' }
$room = [guid]::NewGuid().ToString()
"insert into db_hotel.rooms(id,hotel_id,room_type,price_per_night,currency,capacity,available_rooms) values('$room','$($hotel.id)','double',100,'EUR',2,100);" |
    docker exec -i travelbook-demo-mysql sh -c "mysql -h127.0.0.1 -uroot -proot123 2>/dev/null"
if ($LASTEXITCODE -ne 0) { throw 'Could not add the sample room. Run stop.ps1.' }
@{ flight=$flight.id; room=$room; car=$car.id } | ConvertTo-Json | Set-Content "$PSScriptRoot\seed.json"
Write-Host ''
Write-Host 'Ready. Make a booking with book.ps1. Stop everything with stop.ps1.'
