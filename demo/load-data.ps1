# Loads demo\data.json into the running app (run start.ps1 first).
$ErrorActionPreference = 'Stop'
$data = Get-Content "$PSScriptRoot\data.json" -Raw | ConvertFrom-Json
$api = 'http://localhost:8080'
function Send-Json($path, $body) { Invoke-RestMethod "$api$path" -Method Post -ContentType 'application/json' -Body ($body | ConvertTo-Json -Depth 5) }
function Copy-Without($item, $names) { $copy = @{}; foreach ($p in $item.PSObject.Properties) { if ($p.Name -notin $names) { $copy[$p.Name] = $p.Value } }; $copy }

$flights = @{}; $hotels = @{}; $cars = @{}
foreach ($f in $data.flights) { $flights[$f.key] = @{ id = (Send-Json '/api/flights' (Copy-Without $f 'key')).id; price = $f.price } }
foreach ($c in $data.cars)    { $cars[$c.key]    = @{ id = (Send-Json '/api/cars' (Copy-Without $c 'key')).id; price = $c.pricePerDay } }
foreach ($h in $data.hotels) {
    $hotel = Send-Json '/api/hotels' (Copy-Without $h 'key','room')
    $room = [guid]::NewGuid().ToString()
    # The hotel service has no request to create a room, so the room is inserted in its database.
    "insert into db_hotel.rooms(id,hotel_id,room_type,price_per_night,currency,capacity,available_rooms) values('$room','$($hotel.id)','$($h.room.type)',$($h.room.pricePerNight),'EUR',$($h.room.capacity),$($h.room.rooms));" |
        docker exec -i travelbook-demo-mysql sh -c "mysql -h127.0.0.1 -uroot -proot123 2>/dev/null"
    if ($LASTEXITCODE -ne 0) { throw "Could not add the room of $($h.name)." }
    $hotels[$h.key] = @{ id = $hotel.id; room = $room; price = $h.room.pricePerNight }
}

function New-TripBody($city, $passenger, $seats, $from, $to) {
    $days = ([datetime]$to - [datetime]$from).Days
    @{ userId = [guid]::NewGuid().ToString(); currency = 'EUR'
       flight = @{ flightId = $flights[$city].id; seats = $seats; passengerName = $passenger; expectedPrice = $flights[$city].price * $seats }
       hotel  = @{ roomId = $hotels[$city].room; checkIn = $from; checkOut = $to; rooms = 1; guests = 2; expectedPrice = $hotels[$city].price * $days }
       car    = @{ carId = $cars[$city].id; pickupDate = $from; returnDate = $to; expectedPrice = $cars[$city].price * $days } }
}
function Wait-Trip($id) {
    foreach ($i in 1..30) {
        Start-Sleep 1
        $b = Invoke-RestMethod "$api/api/bookings/$id"
        if ($b.status -notin 'PENDING','PAYMENT_PENDING') { break }
    }
    $b
}

$results = foreach ($t in $data.trips) {
    $b = Wait-Trip (Send-Json '/api/bookings' (New-TripBody $t.city $t.passenger $t.seats $t.from $t.to)).id
    if ($t.cancel) { Invoke-RestMethod "$api/api/bookings/$($b.id)/cancel" -Method Put | Out-Null; Start-Sleep 3; $b = Invoke-RestMethod "$api/api/bookings/$($b.id)" }
    [pscustomobject]@{ Trip = $t.label; Status = $b.status; Total = $b.totalAmount; BookingId = $b.id }
}

# A ready-to-paste request for Swagger: POST /api/bookings
New-TripBody 'istanbul' 'Test Passenger' 1 '2027-08-05' '2027-08-08' | ConvertTo-Json -Depth 5 | Set-Content "$PSScriptRoot\swagger-booking.json" -Encoding ascii
$results | Format-Table -AutoSize | Out-String -Width 200 | Tee-Object "$PSScriptRoot\loaded-bookings.txt"
