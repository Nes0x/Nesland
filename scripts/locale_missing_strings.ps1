[CmdletBinding()]
param([Parameter(Mandatory)][string]$Language)
$ErrorActionPreference = 'Stop'
# Print UTF-8 JSON with missing base string keys, allowing contributors to
# translate manageable batches without editing generated upstream files.
[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
$res = Join-Path (Split-Path $PSScriptRoot -Parent) 'app/src/main/res'
[xml]$config = [IO.File]::ReadAllText((Join-Path (Split-Path (Split-Path $PSScriptRoot -Parent) -Parent) 'nesland-island-kit/island-cards-core/src/main/res/xml/island_kit_locales_config.xml'))
$tags = @($config.'locale-config'.locale | ForEach-Object {
    $_.GetAttribute('name', 'http://schemas.android.com/apk/res/android')
})
$tag = $tags | Where-Object { $_ -ieq $Language } | Select-Object -First 1
if (!$tag) { throw 'Select a canonical language tag listed in locales_config.xml.' }
function Read-Strings($directory) {
    $strings = @{}
    foreach ($file in Get-ChildItem "$directory/*.xml" -ErrorAction SilentlyContinue) {
        [xml]$xml = [IO.File]::ReadAllText($file.FullName)
        foreach ($entry in $xml.resources.ChildNodes) {
            if ($entry -is [Xml.XmlElement] -and $entry.LocalName -eq 'string' -and
                $entry.GetAttribute('translatable') -ne 'false') {
                $strings[$entry.GetAttribute('name')] = $entry.InnerXml
            }
        }
    }
    return $strings
}
$base = Read-Strings (Join-Path $res 'values')
$translated = if ($tag -eq 'en') { $base } else { Read-Strings (Join-Path $res ('values-' + ($tag -replace '-','-r'))) }
$missing = @($base.Keys | Sort-Object | Where-Object { !$translated.ContainsKey($_) } | ForEach-Object {
    [ordered]@{ key = $_; englishXml = $base[$_] }
})
[ordered]@{ locale = $tag; missing = $missing } | ConvertTo-Json -Depth 4
