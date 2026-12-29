# Imports only unchanged, format-compatible, genuinely translated upstream strings.
# It owns upstream_compatible_strings.xml only. Hand-authored files are never replaced.
[CmdletBinding()]
param([string]$UpstreamCommit = '6f0d3033924be7c28f1cbfe1585e41bd65c697ed')
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
$utf8 = [Text.UTF8Encoding]::new($false)
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $res = 'app/src/main/res'
    $fileName = 'upstream_compatible_strings.xml'
    $paths = @(git ls-tree -r --name-only $UpstreamCommit "$res" | Where-Object { $_ -like '*.xml' })
    if ($LASTEXITCODE -ne 0 -or !$paths.Count) { throw 'Required upstream tree is unavailable.' }

    function Read-Xml([string]$content) {
        $doc = [Xml.XmlDocument]::new()
        $doc.LoadXml($content)
        return ,$doc
    }
    function Read-Entries([string[]]$paths, [bool]$upstream) {
        $entries = @{}
        foreach ($p in $paths) {
            if ($upstream) {
                $content = (git show "${UpstreamCommit}:$p") -join "`n"
                if ($LASTEXITCODE -ne 0) { throw "Cannot read upstream $p" }
            } else { $content = [IO.File]::ReadAllText($p) }
            $doc = Read-Xml $content
            foreach ($e in $doc.resources.ChildNodes) {
                if ($e -isnot [Xml.XmlElement] -or $e.LocalName -notin @('string', 'string-array', 'plurals')) { continue }
                if ($e.GetAttribute('translatable') -eq 'false') { continue }
                $key = $e.LocalName + ':' + $e.GetAttribute('name')
                if ($entries.ContainsKey($key)) { throw "Duplicate resource $key in $p" }
                $entries[$key] = $e
            }
        }
        return $entries
    }
    function Plain-String($e) {
        return $e.LocalName -eq 'string' -and @($e.ChildNodes | Where-Object { $_ -is [Xml.XmlElement] }).Count -eq 0
    }
    function Normalize([string]$value) { return ($value -replace '\s+', ' ').Trim() }
    function Format-Signature([string]$value) {
        # Compare positional printf signatures and reject ambiguous formatting syntax.
        # Literal escaped %% is allowed; raw '%' is not guessed.
        $tokens = [Collections.Generic.List[string]]::new()
        $position = 0
        $regex = [regex]'%(?:%|(?:[1-9][0-9]*\$)?[-#+ 0,(]*[0-9]*(?:\.[0-9]+)?[bBhHsScCdoxXeEfgGaA])'
        while ($position -lt $value.Length) {
            $i = $value.IndexOf('%', $position)
            if ($i -lt 0) { break }
            $m = $regex.Match($value, $i)
            if (!$m.Success -or $m.Index -ne $i) { return $null }
            $tokens.Add($m.Value)
            $position = $m.Index + $m.Length
        }
        return 'valid:' + ($tokens -join '|')
    }
    function Safe-Candidate($origin, $base, $candidate) {
        if (!(Plain-String $origin) -or !(Plain-String $base) -or !(Plain-String $candidate)) { return $false }
        if ($origin.GetAttribute('formatted') -cne $base.GetAttribute('formatted') -or
            $base.GetAttribute('formatted') -cne $candidate.GetAttribute('formatted')) { return $false }
        $oldText = Normalize $origin.InnerText
        if ($oldText -cne (Normalize $base.InnerText)) { return $false }
        $text = $candidate.InnerText
        if (!$text.Trim() -or (Normalize $text) -ceq $oldText) { return $false }
        if ($text -match '(?i)essentials|sameerasw|sameera\.sw|https?://') { return $false }
        if ($text -match '^\s*[@?]' -or $text -match '[\x00-\x08\x0B\x0C\x0E-\x1F]') { return $false }
        # Android resources require valid escapes and quote handling. Skip doubtful
        # entries rather than repairing arbitrary translations without review.
        $unescaped = $text -replace "\\(?:[\\'""nt?@]|u[0-9a-fA-F]{4})", ''
        if ($unescaped.Contains('\')) { return $false }
        if ($unescaped -match "['""]" -and $text -notmatch '^"[^"]*"$') { return $false }
        $sourceFormat = Format-Signature $base.InnerText
        $targetFormat = Format-Signature $text
        return $null -ne $sourceFormat -and $sourceFormat -ceq $targetFormat
    }

    $base = Read-Entries @(Get-ChildItem "$res/values/*.xml" | ForEach-Object FullName) $false
    $old = Read-Entries @($paths | Where-Object { $_ -match '/values/[^/]+\.xml$' }) $true
    $common = @($base.Keys | Where-Object {
        $old.ContainsKey($_) -and (Plain-String $base[$_]) -and (Plain-String $old[$_]) -and
        (Normalize $base[$_].InnerText) -ceq (Normalize $old[$_].InnerText)
    })
    $config = Read-Xml ([IO.File]::ReadAllText((Resolve-Path "../nesland-island-kit/island-cards-core/src/main/res/xml/island_kit_locales_config.xml")))
    $tags = @($config.'locale-config'.locale | ForEach-Object { $_.GetAttribute('name', 'http://schemas.android.com/apk/res/android') })
    $special = @{
        'he' = @('values-he','values-iw-rIL')
        'id' = @('values-id','values-in-rID')
        'pt-BR' = @('values-pt-rBR','values-pt')
        'pt-PT' = @('values-pt-rPT')
        'zh-CN' = @('values-zh-rCN','values-zh')
        'zh-TW' = @('values-zh-rTW')
    }
    # Upstream selector uses these languages without a regional suffix; the
    # specific upstream files can supplement missing generic entries.
    $regions = @{
        ach='UG'; af='ZA'; ar='SA'; ca='ES'; cs='CZ'; da='DK'; de='DE'; el='GR';
        es='ES'; fi='FI'; fr='FR'; hu='HU'; it='IT'; ja='JP'; kk='KZ'; ko='KR';
        nl='NL'; no='NO'; ro='RO'; ru='RU'; si='LK'; sr='SP'; sv='SE'; tr='TR';
        uk='UA'; vi='VN'
    }
    $report = [Collections.Generic.List[string]]::new()
    $report.Add('# Localization coverage')
    $report.Add('')
    $report.Add("Pinned upstream: $UpstreamCommit (original Essentials; MIT license).")
    $report.Add('')
    $report.Add('English and Polish are the maintained base languages. The other 39 locales combine community and machine-assisted translations. Android falls back to English for new or missing text. This table counts app resources, including plurals, search keywords and formatted descriptions. The app supplies additional editor translations in `island-kit-translations/src/main/res`.')
    $report.Add('')
    $report.Add('The import keeps unchanged plain strings with compatible formatting, escaping and branding. App translations take priority. Counts measure coverage only. Native speakers can help refine wording using [the translation editor](TRANSLATIONS.md).')
    $report.Add('')
    $report.Add('Run `scripts/import_compatible_locales.ps1` to refresh imported resources and this report. Use `scripts/locale_missing_strings.ps1 -Language de` (substitute a canonical language tag) for a JSON list of missing strings and English XML. Add translations in a separate XML resource file; never edit generated upstream imports.')
    $report.Add('')
    $report.Add('| Language | Imported | App translations | App translatable entries | Remaining |')
    $report.Add('| --- | ---: | ---: | ---: | ---: |')
    foreach ($tag in $tags) {
        if ($tag -in @('en','pl')) { continue }
        $folder = 'values-' + ($tag -replace '-','-r')
        $sources = if ($special.ContainsKey($tag)) { $special[$tag] } elseif ($regions.ContainsKey($tag)) {
            @($folder, "$folder-r$($regions[$tag])")
        } else { @($folder) }
        $localized = @()
        foreach ($source in $sources) {
            $entries = Read-Entries @($paths | Where-Object { $_ -like "*/$source/*" }) $true
            $localized += ,$entries
        }
        $output = [Xml.XmlDocument]::new()
        $resources = $output.CreateElement('resources')
        [void]$output.AppendChild($resources)
        $resources.AppendChild($output.CreateComment(' Generated by scripts/import_compatible_locales.ps1; do not edit. ')) | Out-Null
        $destination = Join-Path $res $folder
        $manual = if (Test-Path $destination) {
            Read-Entries @(Get-ChildItem "$destination/*.xml" | Where-Object Name -ne $fileName | ForEach-Object FullName) $false
        } else { @{} }
        $count = 0
        foreach ($key in $common | Sort-Object) {
            if ($manual.ContainsKey($key)) { continue }
            foreach ($entries in $localized) {
                if (!$entries.ContainsKey($key)) { continue }
                $candidate = $entries[$key]
                if (!(Safe-Candidate $old[$key] $base[$key] $candidate)) { continue }
                [void]$resources.AppendChild($output.ImportNode($candidate, $true))
                $count++
                break
            }
        }
        if (!(Test-Path $destination)) { [void](New-Item $destination -ItemType Directory) }
        $settings = [Xml.XmlWriterSettings]::new()
        $settings.Encoding = $utf8
        $settings.Indent = $true
        $settings.NewLineChars = "`n"
        $settings.OmitXmlDeclaration = $false
        $writer = [Xml.XmlWriter]::Create((Join-Path (Get-Location) (Join-Path $destination $fileName)), $settings)
        try { $output.Save($writer) } finally { $writer.Dispose() }
        $manualCount = @($manual.Keys | Where-Object { $base.ContainsKey($_) }).Count
        $remaining = $base.Count - $count - $manualCount
        $report.Add("| $tag | $count | $manualCount | $($base.Count) | $remaining |")
        Write-Output "$tag imported=$count remaining=$remaining"
    }
    [IO.File]::WriteAllLines((Join-Path (Get-Location) 'docs/LOCALIZATION_COVERAGE.md'), $report, $utf8)
} finally { Pop-Location }
