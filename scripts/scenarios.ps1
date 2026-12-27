# The four demo scenarios of the cahier des charges, on the docker compose stack.
# Example: powershell -ExecutionPolicy Bypass -File scripts\scenarios.ps1 nominal
param([Parameter(Mandatory)][ValidateSet('nominal','stopped','broken','duplicate')][string]$Scenario)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$api = 'http://localhost:8080'
$auth = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('travelbook:travelbook123')) }

function New-Trip {
    $day = (Get-Date '2028-01-01').AddDays((Get-Random -Maximum 3000))   # a car can be booked once per date
    $from = $day.ToString('yyyy-MM-dd'); $to = $day.AddDays(2).ToString('yyyy-MM-dd')
    $body = @{ userId='11111111-1111-1111-1111-111111111111'; currency='EUR'
        flight=@{ flightId='f0000000-0000-0000-0000-000000000001'; seats=1; passengerName='Demo'; expectedPrice=180 }
        hotel=@{ roomId='a0000000-0000-0000-0000-000000000001'; checkIn=$from; checkOut=$to; rooms=1; guests=2; expectedPrice=220 }
        car=@{ carId='c0000000-0000-0000-0000-000000000001'; pickupDate=$from; returnDate=$to; expectedPrice=70 } }
    Invoke-RestMethod "$api/api/bookings" -Method Post -ContentType 'application/json' -Body ($body | ConvertTo-Json -Depth 4)
}
function Get-Trip($id) { Invoke-RestMethod "$api/api/bookings/$id" }
function Wait-Trip($id) { foreach ($i in 1..40) { Start-Sleep 1; $b = Get-Trip $id; if ($b.status -notin 'PENDING','PAYMENT_PENDING') { break } }; $b }
function Get-Queue($name) { Invoke-RestMethod "http://localhost:15672/api/queues/%2F/$name" -Headers $auth }
function Publish-Event($key, $envelope) {
    $body = @{ properties=@{ content_type='application/json' }; routing_key=$key; payload=($envelope | ConvertTo-Json -Depth 5); payload_encoding='string' }
    Invoke-RestMethod 'http://localhost:15672/api/exchanges/%2F/travelbook.events/publish' -Method Post -Headers $auth -ContentType 'application/json' -Body ($body | ConvertTo-Json -Depth 5) | Out-Null
}
function New-Envelope($bookingId, $type, $payload) {
    @{ eventId=[guid]::NewGuid().ToString(); bookingId=$bookingId; type=$type; version=1; occurredAt=(Get-Date).ToUniversalTime().ToString('o'); payload=$payload }
}

switch ($Scenario) {
    'nominal' {
        $b = Wait-Trip (New-Trip).id
        Write-Host "Trip $($b.id): $($b.status), total $($b.totalAmount) $($b.currency)"
    }
    'stopped' {
        docker compose --project-directory $root stop flight-service
        $trips = 1..5 | ForEach-Object { (New-Trip).id }
        Start-Sleep 8
        Write-Host "Messages waiting for flight-service: $((Get-Queue 'flight.reservation.requests').messages)"
        docker compose --project-directory $root start flight-service
        foreach ($id in $trips) { Write-Host "$id : $((Wait-Trip $id).status)" }
    }
    'broken' {
        $id = (Wait-Trip (New-Trip).id).id
        Publish-Event 'flight.reserved' (New-Envelope $id 'FlightReserved' @{})
        Start-Sleep 12
        Write-Host "Messages in booking.events.queue.dlq: $((Get-Queue 'booking.events.queue.dlq').messages)"
        Write-Host 'The 3 attempts are visible with: docker compose logs booking-service'
    }
    'duplicate' {
        $id = (Wait-Trip (New-Trip).id).id
        $event = New-Envelope $id 'TripNote' @{ note='sent twice' }
        Publish-Event 'trip.note' $event
        Publish-Event 'trip.note' $event
        Start-Sleep 3
        $stored = @(Invoke-RestMethod "$api/api/bookings/$id/events" | ForEach-Object { $_ } | Where-Object { $_.eventData.eventId -eq $event.eventId })
        Write-Host "Event $($event.eventId) sent twice, stored $($stored.Count) time(s)"
    }
}
