# Books one flight + hotel + car and prints the result.
# -ShownPrice 90 pretends the client saw an old, cheaper flight price (the real one is 100).
param([int]$ShownPrice = 100)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path "$PSScriptRoot\seed.json")) { throw 'Run start.ps1 first.' }
$s = Get-Content "$PSScriptRoot\seed.json" -Raw | ConvertFrom-Json
$day = (Get-Date '2027-07-01').AddDays((Get-Random -Maximum 3000))   # a car can be booked once per date
$from = $day.ToString('yyyy-MM-dd'); $to = $day.AddDays(2).ToString('yyyy-MM-dd')
$body = @{ userId=[guid]::NewGuid().ToString(); currency='EUR'
    flight=@{ flightId=$s.flight; seats=1; passengerName='Demo Passenger'; expectedPrice=$ShownPrice }
    hotel=@{ roomId=$s.room; checkIn=$from; checkOut=$to; rooms=1; guests=2; expectedPrice=200 }
    car=@{ carId=$s.car; pickupDate=$from; returnDate=$to; expectedPrice=80 } } | ConvertTo-Json -Depth 4
$b = Invoke-RestMethod 'http://localhost:8080/api/bookings' -Method Post -ContentType 'application/json' -Body $body
Write-Host "Booking $($b.id) : $($b.status)"
foreach ($i in 1..20) {
    Start-Sleep 1
    $b = Invoke-RestMethod "http://localhost:8080/api/bookings/$($b.id)"
    if ($b.status -notin 'PENDING','PAYMENT_PENDING') { break }
}
Write-Host "Result : $($b.status)   total $($b.totalAmount) $($b.currency)   $($b.failureReason)"
$b.items | Format-Table type, price, status -AutoSize
