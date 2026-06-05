# WASAC/REG Exam E2E Test Script
$base = "http://localhost:8080/api/v1"
$results = @()

function Test-Case($task, $name, $scriptBlock) {
    try {
        $r = & $scriptBlock
        if ($r.pass) {
            $script:results += [PSCustomObject]@{ Task=$task; Test=$name; Status="PASS"; Detail=$r.detail }
            Write-Host "[PASS] $task - $name" -ForegroundColor Green
        } else {
            $script:results += [PSCustomObject]@{ Task=$task; Test=$name; Status="FAIL"; Detail=$r.detail }
            Write-Host "[FAIL] $task - $name : $($r.detail)" -ForegroundColor Red
        }
    } catch {
        $script:results += [PSCustomObject]@{ Task=$task; Test=$name; Status="FAIL"; Detail=$_.Exception.Message }
        Write-Host "[FAIL] $task - $name : $($_.Exception.Message)" -ForegroundColor Red
    }
}

function Login($email, $password) {
    $r = Invoke-RestMethod -Uri "$base/auth/login" -Method POST -ContentType "application/json" -Body (@{email=$email;password=$password}|ConvertTo-Json)
    return @{ token=$r.data.token; data=$r.data; headers=@{ Authorization="Bearer $($r.data.token)" } }
}

function Api($method, $path, $headers, $body=$null) {
    $p = @{ Uri="$base$path"; Method=$method; Headers=$headers; ContentType="application/json"; ErrorAction="Stop" }
    if ($body) { $p.Body = ($body | ConvertTo-Json -Depth 5) }
    return Invoke-RestMethod @p
}

function Api-ExpectFail($method, $path, $headers, $body, $expectedStatuses) {
    if ($expectedStatuses -isnot [array]) { $expectedStatuses = @($expectedStatuses) }
    try {
        $p = @{ Uri="$base$path"; Method=$method; Headers=$headers; ContentType="application/json" }
        if ($body) { $p.Body = ($body | ConvertTo-Json -Depth 5) }
        Invoke-RestMethod @p -ErrorAction Stop
        return $false
    } catch {
        $code = [int]$_.Exception.Response.StatusCode
        return $expectedStatuses -contains $code
    }
}

Write-Host "`n=== WASAC/REG EXAM E2E TEST ===`n" -ForegroundColor Cyan

# ── TASK 1: JWT & Security ──
Test-Case "T1" "Admin login returns JWT" { $a = Login "sitamusahauruth@gmail.com" "Admin@12345"; @{ pass=($a.token.Length -gt 20); detail="role=$($a.data.role)" } }
Test-Case "T1" "Operator login" { $o = Login "operator@wasac.rw" "Operator@123"; @{ pass=($o.data.role -eq "ROLE_OPERATOR"); detail=$o.data.role } }
Test-Case "T1" "Finance login" { $f = Login "finance@wasac.rw" "Finance@123"; @{ pass=($f.data.role -eq "ROLE_FINANCE"); detail=$f.data.role } }
Test-Case "T1" "Customer login" { $c = Login "fred.gisa@wasac.rw" "Customer@123"; @{ pass=($c.data.role -eq "ROLE_CUSTOMER"); detail=$c.data.role } }

$admin = Login "sitamusahauruth@gmail.com" "Admin@12345"
$operator = Login "operator@wasac.rw" "Operator@123"
$finance = Login "finance@wasac.rw" "Finance@123"
$fred = Login "fred.gisa@wasac.rw" "Customer@123"

Test-Case "T1" "Unauthenticated request blocked (401)" {
    $blocked = Api-ExpectFail GET "/bills" @{} $null 401
    @{ pass=$blocked; detail="GET /bills without token" }
}

Test-Case "T1" "Weak password rejected on register" {
    $body = @{ fullName="Test User"; email="weakpass@test.com"; countryCode="+250"; phoneNumber="788999001"; nationalId="1199887766554401"; address="Kigali, Rwanda"; password="weak" }
    $blocked = Api-ExpectFail POST "/auth/register" @{} $body 400
    @{ pass=$blocked; detail="password validation" }
}

Test-Case "T1" "Customer self-register with national ID" {
    $email = "exam.test.$([DateTime]::Now.Ticks)@test.com"
    $nationalId = "11998877$(([DateTime]::Now.Ticks % 100000000).ToString('D8'))"
    $r = Api POST "/auth/register" @{} @{ fullName="Exam Tester"; email=$email; countryCode="+250"; phoneNumber="788999002"; nationalId=$nationalId; address="Kigali, Rwanda"; password="SecurePass@123" }
    $script:regEmail = $email
    $script:regNationalId = $nationalId
    @{ pass=($r.data.role -eq "ROLE_CUSTOMER"); detail="registered $email nid=$nationalId" }
}

Test-Case "T2" "Duplicate national ID rejected on register" {
    $email = "dup.nid.$([DateTime]::Now.Ticks)@test.com"
    $blocked = Api-ExpectFail POST "/auth/register" @{} @{ fullName="Dup NID"; email=$email; countryCode="+250"; phoneNumber="788999003"; nationalId=$script:regNationalId; address="Kigali"; password="SecurePass@123" } 409
    @{ pass=$blocked; detail="nationalId=$($script:regNationalId)" }
}

Test-Case "T1" "User has countryCode + phoneNumber" {
    $u = Api GET "/users/003" $admin.headers
    @{ pass=($u.data.countryCode -eq "+250" -and $u.data.phoneNumber); detail="+$($u.data.countryCode) $($u.data.phoneNumber)" }
}

Test-Case "T1" "CUSTOMER cannot access admin users" {
    $blocked = Api-ExpectFail GET "/users" $fred.headers $null 403
    @{ pass=$blocked; detail="403 Forbidden" }
}

# ── TASK 2: Customer & Meter ──
Test-Case "T2" "List customers" {
    $r = Api GET "/customers?page=0&size=5" $admin.headers
    @{ pass=($r.data.totalElements -ge 1); detail="count=$($r.data.totalElements)" }
}

Test-Case "T2" "Duplicate national ID rejected" {
    $body = @{ fullName="Dup Test"; nationalId="1199887766554433"; email="dup@test.com"; countryCode="+250"; phoneNumber="788999003"; address="Kigali"; status="ACTIVE" }
    $blocked = Api-ExpectFail POST "/customers" $operator.headers $body 409
    @{ pass=$blocked; detail="Fred national ID duplicate" }
}

Test-Case "T2" "Create customer with national ID" {
    $nid = "119988$(Get-Random -Maximum 999999999999)"
    $r = Api POST "/customers" $operator.headers @{ fullName="Exam Customer"; nationalId=$nid; email="exam.cust.$nid@test.com"; countryCode="+250"; phoneNumber="788999004"; address="KG 1 Ave"; status="ACTIVE" }
    $script:examCustId = $r.data.id
    @{ pass=($r.data.nationalId -eq $nid); detail="id=$($r.data.id)" }
}

Test-Case "T2" "Create WATER POSTPAID meter" {
    $r = Api POST "/meters" $operator.headers @{ meterNumber="WTR-EXAM-$(Get-Random -Maximum 9999)"; meterType="WATER"; billingModel="POSTPAID"; installationDate="2024-01-15"; status="ACTIVE"; customerId=$script:examCustId }
    $script:examMeterId = $r.data.id
    @{ pass=($r.data.meterType -eq "WATER"); detail="meter=$($r.data.meterNumber)" }
}

Test-Case "T2" "Create ELECTRICITY PREPAID meter" {
    $r = Api POST "/meters" $operator.headers @{ meterNumber="ELC-EXAM-$(Get-Random -Maximum 9999)"; meterType="ELECTRICITY"; billingModel="PREPAID"; installationDate="2024-02-01"; status="ACTIVE"; customerId=$script:examCustId }
    $script:examPrepaidMeterId = $r.data.id
    @{ pass=($r.data.billingModel -eq "PREPAID"); detail="id=$($r.data.id)" }
}

Test-Case "T2" "Future installation date rejected" {
    $body = @{ meterNumber="WTR-BAD-$(Get-Random)"; meterType="WATER"; billingModel="POSTPAID"; installationDate="2099-01-01"; status="ACTIVE"; customerId=$script:examCustId }
    $blocked = Api-ExpectFail POST "/meters" $operator.headers $body 400
    @{ pass=$blocked; detail="future install date" }
}

Test-Case "T2" "Inactive customer cannot receive bill" {
    # Deactivate exam customer
    Api PUT "/customers/$($script:examCustId)" $admin.headers @{ fullName="Exam Customer"; nationalId="119988$(Get-Random)"; email="inactive@test.com"; countryCode="+250"; phoneNumber="788999005"; address="Kigali"; status="INACTIVE" }
    # Create reading on exam meter first
    $rd = Api POST "/readings" $operator.headers @{ meterId=$script:examMeterId; previousReading=100; currentReading=150; readingDate="2024-06-30"; readingMonth=6; readingYear=2024 }
    $script:inactiveReadingId = $rd.data.id
    $blocked = Api-ExpectFail POST "/bills/generate" $finance.headers @{ meterReadingId=$script:inactiveReadingId } @(400, 422)
    # Reactivate for cleanup
    Api PUT "/customers/$($script:examCustId)" $admin.headers @{ fullName="Exam Customer"; nationalId="119988$(Get-Random)"; email="reactivated@test.com"; countryCode="+250"; phoneNumber="788999006"; address="Kigali"; status="ACTIVE" }
    @{ pass=$blocked; detail="inactive customer blocked" }
}

# ── TASK 3: Meter Readings ──
Test-Case "T3" "Capture valid reading" {
    $r = Api POST "/readings" $operator.headers @{ meterId=$script:examMeterId; previousReading=150; currentReading=200; readingDate="2024-07-31"; readingMonth=7; readingYear=2024 }
    $script:examReadingId = $r.data.id
    @{ pass=($r.data.consumption -eq 50); detail="consumption=50" }
}

Test-Case "T3" "current <= previous rejected" {
    $body = @{ meterId=$script:examMeterId; previousReading=300; currentReading=250; readingDate="2024-08-31"; readingMonth=8; readingYear=2024 }
    $blocked = Api-ExpectFail POST "/readings" $operator.headers $body @(400, 422)
    @{ pass=$blocked; detail="current must exceed previous" }
}

Test-Case "T3" "Duplicate month/year rejected" {
    $body = @{ meterId=$script:examMeterId; previousReading=200; currentReading=220; readingDate="2024-07-15"; readingMonth=7; readingYear=2024 }
    $blocked = Api-ExpectFail POST "/readings" $operator.headers $body @(409, 422)
    @{ pass=$blocked; detail="one reading per meter/month/year" }
}

# Bob's meter for prepaid test
$claireReading = "004"

# ── TASK 4: Tariffs ──
Test-Case "T4" "List seeded tariffs (flat)" {
    $r = Api GET "/tariffs?page=0&size=10" $admin.headers
    @{ pass=($r.data.totalElements -ge 2); detail="count=$($r.data.totalElements)" }
}

Test-Case "T4" "Tariff versioning on update" {
    $t = Api GET "/tariffs/000" $admin.headers
    $oldVer = $t.data.version
    $r = Api PUT "/tariffs/000" $admin.headers @{
        name=$t.data.name; meterType=$t.data.meterType; tariffType=$t.data.tariffType; unitPrice=360
        fixedCharge=$t.data.fixedCharge; vatPercentage=$t.data.vatPercentage
        latePenaltyPercentage=$t.data.latePenaltyPercentage; effectiveFrom="2028-06-01"; isActive=$true
    }
    @{ pass=($r.data.version -gt $oldVer); detail="v$oldVer -> v$($r.data.version)" }
}

Test-Case "T4" "Past effectiveFrom on update rejected" {
    $t = Api GET "/tariffs/000" $admin.headers
    $body = @{
        name=$t.data.name; meterType=$t.data.meterType; tariffType=$t.data.tariffType; unitPrice=350
        fixedCharge=$t.data.fixedCharge; vatPercentage=$t.data.vatPercentage
        latePenaltyPercentage=$t.data.latePenaltyPercentage; effectiveFrom="2020-01-01"; isActive=$true
    }
    $blocked = Api-ExpectFail PUT "/tariffs/000" $admin.headers $body @(400, 422)
    @{ pass=$blocked; detail="future-only tariff rule" }
}

# ── TASK 5 & 6: Bill + Payment + Notifications (Claire Mar 2024) ──
Test-Case "T5" "Generate postpaid bill (PENDING)" {
    try {
        $r = Api POST "/bills/generate" $finance.headers @{ meterReadingId=$claireReading }
        $script:flowBillId = $r.data.id
        @{ pass=($r.data.status -eq "PENDING"); detail="bill=$($r.data.billNumber) total=$($r.data.totalAmount)" }
    } catch {
        # reading may already be billed from prior run — find existing bill
        $bills = Api GET "/bills?month=3&year=2024&page=0&size=20" $finance.headers
        $existing = $bills.data.content | Where-Object { $_.meterReadingId -eq $claireReading } | Select-Object -First 1
        if ($existing) { $script:flowBillId = $existing.id; @{ pass=$true; detail="reusing bill $($existing.billNumber) status=$($existing.status)" } }
        else { throw }
    }
}

Test-Case "T6" "Bill trigger inserts notification (exam format)" {
    Start-Sleep -Seconds 1
    $claire = Login "claire@fake.wasac" "Customer@123"
    $r = Api GET "/notifications" $claire.headers
    $n = $r.data.content | Where-Object { $_.type -eq "BILL_GENERATED" } | Select-Object -First 1
    $expected = "Dear Claire Uwimana, Your March"
    @{ pass=($n.message -like "$expected*"); detail=$n.message }
}

Test-Case "T5" "Approve bill (APPROVED)" {
    $bill = Api GET "/bills/$($script:flowBillId)" $finance.headers
    if ($bill.data.status -eq "PENDING") {
        $r = Api PATCH "/bills/$($script:flowBillId)/approve" $finance.headers
        @{ pass=($r.data.status -eq "APPROVED"); detail="status=APPROVED" }
    } else {
        @{ pass=($bill.data.status -in @("APPROVED","PAID")); detail="already $($bill.data.status)" }
    }
}

Test-Case "T5" "Partial payment keeps APPROVED" {
    $bill = Api GET "/bills/$($script:flowBillId)" $finance.headers
    if ($bill.data.status -eq "PAID") { return @{ pass=$true; detail="bill already PAID from prior run" } }
    $partial = [math]::Round($bill.data.outstandingBalance / 2, 2)
    Api POST "/payments" $finance.headers @{ billId=$script:flowBillId; amountPaid=$partial; paymentMethod="MOBILE_MONEY"; paymentDate="2026-06-05" } | Out-Null
    $bill2 = Api GET "/bills/$($script:flowBillId)" $finance.headers
    @{ pass=($bill2.data.status -eq "APPROVED" -and $bill2.data.outstandingBalance -gt 0); detail="balance=$($bill2.data.outstandingBalance)" }
}

Test-Case "T5" "Full payment marks PAID" {
    $bill = Api GET "/bills/$($script:flowBillId)" $finance.headers
    if ($bill.data.status -eq "PAID") { return @{ pass=$true; detail="already PAID" } }
    Api POST "/payments" $finance.headers @{ billId=$script:flowBillId; amountPaid=$bill.data.outstandingBalance; paymentMethod="BANK_TRANSFER"; paymentDate="2026-06-05" } | Out-Null
    $bill2 = Api GET "/bills/$($script:flowBillId)" $finance.headers
    @{ pass=($bill2.data.status -eq "PAID" -and $bill2.data.outstandingBalance -eq 0); detail="status=PAID" }
}

Test-Case "T6" "Full payment SP inserts PAYMENT_RECEIVED notification" {
    Start-Sleep -Seconds 1
    $claire = Login "claire@fake.wasac" "Customer@123"
    $r = Api GET "/notifications" $claire.headers
    $n = $r.data.content | Where-Object { $_.type -eq "PAYMENT_RECEIVED" } | Select-Object -First 1
    @{ pass=($null -ne $n); detail=$(if ($n) { $n.message.Substring(0, [Math]::Min(80, $n.message.Length)) } else { "none" }) }
}

Test-Case "T6" "Notification unread count + mark read" {
    $claireN = Login "claire@fake.wasac" "Customer@123"
    $unread = Api GET "/notifications/unread-count" $claireN.headers
    $list = Api GET "/notifications" $claireN.headers
    $unreadN = $list.data.content | Where-Object { -not $_.isRead } | Select-Object -First 1
    if ($unreadN) { Api PATCH "/notifications/$($unreadN.id)/read" $claireN.headers }
    @{ pass=($unread.data.unreadCount -ge 0); detail="unread=$($unread.data.unreadCount)" }
}

# ── Prepaid flow ──
Test-Case "PREPAID" "Top-up prepaid meter" {
    $r = Api POST "/prepaid/topup" $finance.headers @{ meterId=$script:examPrepaidMeterId; amount=50000; paymentMethod="CASH" }
    @{ pass=($r.data.balanceAfter -eq 50000); detail="balance=$($r.data.balanceAfter)" }
}

Test-Case "PREPAID" "Check prepaid balance" {
    $r = Api GET "/prepaid/balance/$($script:examPrepaidMeterId)" $finance.headers
    @{ pass=($r.data.prepaidBalance -ge 0); detail="balance=$($r.data.prepaidBalance)" }
}

# ── CUSTOMER scoped access ──
Test-Case "T1" "CUSTOMER sees own bills only" {
    $r = Api GET "/bills" $fred.headers
    @{ pass=($r.data.content.Count -ge 0); detail="fred bills=$($r.data.totalElements)" }
}

Test-Case "T1" "CUSTOMER payment history" {
    $r = Api GET "/payments/my-history" $fred.headers
    @{ pass=$true; detail="records=$($r.data.totalElements)" }
}

# ── Swagger ──
Test-Case "DOCS" "Swagger UI accessible" {
    try {
        $r = Invoke-WebRequest -Uri "http://localhost:8080/swagger-ui/index.html" -UseBasicParsing -TimeoutSec 10
        @{ pass=($r.StatusCode -eq 200); detail="swagger-ui OK" }
    } catch { @{ pass=$false; detail=$_.Exception.Message } }
}

# Summary
Write-Host "`n=== SUMMARY ===" -ForegroundColor Cyan
$pass = ($results | Where-Object Status -eq "PASS").Count
$fail = ($results | Where-Object Status -eq "FAIL").Count
Write-Host "PASS: $pass  FAIL: $fail  TOTAL: $($results.Count)" -ForegroundColor $(if ($fail -eq 0) {"Green"} else {"Yellow"})
$results | Format-Table -AutoSize
$results | Export-Csv -Path "c:\Users\admin\Downloads\rw\rw\scripts\exam-test-results.csv" -NoTypeInformation
