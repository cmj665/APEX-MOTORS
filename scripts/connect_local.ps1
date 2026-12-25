$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$config = Join-Path $project 'src/main/resources/application-dev.yaml'
$compiled = Join-Path $project 'target/classes/application-dev.yaml'
$mysql = (Get-Command mysql.exe -ErrorAction Stop).Source
$utf8 = [System.Text.UTF8Encoding]::new($false)
$content = [IO.File]::ReadAllText($config, $utf8)
$passwordLine = [regex]'(?m)^(\s*password:[ \t]*).*?(?=\r?$)'
if ($passwordLine.Matches($content).Count -ne 1) {
    throw 'Expected one datasource password in application-dev.yaml.'
}

$secret = Read-Host 'MySQL root password for localhost:3306' -AsSecureString
$password = [System.Net.NetworkCredential]::new('root', $secret).Password
$previous = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = $password
    $query = 'SELECT DATABASE(), CURRENT_USER(), (SELECT COUNT(*) FROM brand), (SELECT COUNT(*) FROM car)'
    & $mysql --no-defaults --protocol=TCP --host=localhost --port=3306 --user=root --connect-timeout=5 --default-character-set=utf8mb4 --batch --database=apex_motors --execute=$query
    if ($LASTEXITCODE -ne 0) {
        throw 'MySQL login or catalog query failed. Configuration was not changed.'
    }
    # YAML single-quoted strings escape apostrophes by doubling them.
    $value = "'" + $password.Replace("'", "''") + "'"
    $updated = $passwordLine.Replace($content, { param($match) $match.Groups[1].Value + $value })
    [IO.File]::WriteAllText($config, $updated, $utf8)
    if (Test-Path -LiteralPath $compiled) {
        [IO.File]::WriteAllText($compiled, $updated, $utf8)
    }
    Write-Host 'MySQL verified. Restart ApexApplication in IDEA.'
} finally {
    $env:MYSQL_PWD = $previous
    $secret.Dispose()
}
