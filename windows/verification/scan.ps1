param([Parameter(Mandatory)][string]$ZXingJar)
$ErrorActionPreference='Stop'
$root=Join-Path $env:TEMP 'Spool-Windows-checks'
$catalog=Get-Content (Join-Path $PSScriptRoot '../web/content/templates.json') -Raw | ConvertFrom-Json
$expectations=foreach($name in 'M220','M02S'){
    for($i=0;$i -lt $catalog.Count;$i++){
        $d=$catalog[$i]
        if($name -eq 'M02S' -and $d[1] -gt 53){continue}
        foreach($l in $d[4]){
            if($l[0] -in 'barcode','qr'){"$name-$i"+[char]9+$l[1]}
        }
    }
}
$expectations | Set-Content "$root/codes.tsv" -Encoding utf8NoBOM
java --class-path $ZXingJar "$PSScriptRoot/Scan.java" $root "$root/codes.tsv"
if ($LASTEXITCODE) {throw 'Code scan failed'}
