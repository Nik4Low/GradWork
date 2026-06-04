param(
  [string]$MarkdownPath = $null,
  [string]$DocxPath = $null
)

# Auto-elevate as Administrator (pass through parameters)
if (-not ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole] "Administrator")) {
  $psi = New-Object System.Diagnostics.ProcessStartInfo
  $psi.FileName = "powershell"
  $argsList = @('-NoProfile','-ExecutionPolicy','Bypass','-File',('"' + $PSCommandPath + '"'))
  if ($PSBoundParameters.ContainsKey('MarkdownPath') -and $MarkdownPath) { $argsList += @('-MarkdownPath',('"' + $MarkdownPath + '"')) }
  if ($PSBoundParameters.ContainsKey('DocxPath') -and $DocxPath) { $argsList += @('-DocxPath',('"' + $DocxPath + '"')) }
  $psi.Arguments = ($argsList -join ' ')
  $psi.Verb = "runas"
  try { [System.Diagnostics.Process]::Start($psi) | Out-Null } catch { Write-Error "Отказано в повышении прав (UAC)."; exit 1 }
  exit 0
}

# Resolve project directories
$toolsDir = $PSScriptRoot
$appDir = Split-Path -Path $toolsDir -Parent           # v_network...
$projectRoot = Split-Path -Path $appDir -Parent        # !Praktika root

# Pick Markdown source if not provided: choose the largest .md in appDir
if (-not $MarkdownPath) {
  $mdFiles = Get-ChildItem -LiteralPath $appDir -Filter *.md -File | Sort-Object Length -Descending
  if ($mdFiles -and $mdFiles.Count -gt 0) {
    $MarkdownPath = $mdFiles[0].FullName
  } else {
    throw "Markdown source (*.md) not found in: $appDir. Pass -MarkdownPath explicitly."
  }
}

# Pick documentation folder if exists (name contains 'doc' in any language); else use Markdown directory
if (-not $DocxPath) {
  $docsDir = $null
  $candidateDirs = Get-ChildItem -LiteralPath $projectRoot -Directory -Force
  foreach ($d in $candidateDirs) {
    $name = $d.Name.ToLowerInvariant()
    if ($name -match 'doc' -or $name -match 'док') { $docsDir = $d.FullName; break }
  }
  if (-not $docsDir) { $docsDir = Split-Path -Path $MarkdownPath -Parent }
  if (-not (Test-Path -LiteralPath $docsDir)) { New-Item -ItemType Directory -Force -Path $docsDir | Out-Null }
  $DocxPath = Join-Path -Path $docsDir -ChildPath 'Пояснительная записка.docx'
}

# Resolve paths
$md = Resolve-Path -LiteralPath $MarkdownPath
$docxDir = (Split-Path -Path $DocxPath -Parent)
if (-not (Test-Path -LiteralPath $docxDir)) { New-Item -ItemType Directory -Force -Path $docxDir | Out-Null }
$htmlPath = Join-Path -Path $docxDir -ChildPath (([System.IO.Path]::GetFileNameWithoutExtension($DocxPath)) + ".html")

# Read Markdown content
$mdContent = Get-Content -LiteralPath $md -Raw -Encoding UTF8

# Very basic Markdown -> HTML conversion (fallback). If pandoc available, prefer it
function Convert-MdToHtml([string]$text) {
  $html = $text
  $html = $html -replace '```([\s\S]*?)```','<pre><code>$1</code></pre>'
  $html = $html -replace '(?m)^######\s+(.*)$','<h6>$1</h6>'
  $html = $html -replace '(?m)^#####\s+(.*)$','<h5>$1</h5>'
  $html = $html -replace '(?m)^####\s+(.*)$','<h4>$1</h4>'
  $html = $html -replace '(?m)^###\s+(.*)$','<h3>$1</h3>'
  $html = $html -replace '(?m)^##\s+(.*)$','<h2>$1</h2>'
  $html = $html -replace '(?m)^#\s+(.*)$','<h1>$1</h1>'
  $html = $html -replace '\*\*([^*]+)\*\*','<strong>$1</strong>'
  $html = $html -replace '\*([^*]+)\*','<em>$1</em>'
  $html = $html -replace '`([^`]+)`','<code>$1</code>'
  $lines = $html -split "\r?\n"
  $converted = New-Object System.Collections.Generic.List[string]
  $inList = $false
  foreach ($line in $lines) {
    if ($line -match '^\s*[-•]\s+') {
      if (-not $inList) { $converted.Add('<ul>'); $inList = $true }
      $converted.Add('<li>' + ($line -replace '^\s*[-•]\s+','') + '</li>')
    } else {
      if ($inList) { $converted.Add('</ul>'); $inList = $false }
      if ($line -match '^<h[1-6]>') { $converted.Add($line) }
      elseif ($line -match '^<pre>') { $converted.Add($line) }
      elseif ([string]::IsNullOrWhiteSpace($line)) { $converted.Add('<p></p>') }
      else { $converted.Add('<p>' + $line + '</p>') }
    }
  }
  if ($inList) { $converted.Add('</ul>') }
  return ($converted -join "`n")
}

$htmlBody = Convert-MdToHtml -text $mdContent

# Wrap into HTML document with basic Word-friendly styles
$style = @'
<style>
  body { font-family: "Times New Roman", serif; font-size: 14pt; line-height: 1.5; }
  h1 { font-size: 20pt; margin: 12pt 0 6pt 0; }
  h2 { font-size: 18pt; margin: 12pt 0 6pt 0; }
  h3 { font-size: 16pt; margin: 12pt 0 6pt 0; }
  h4, h5, h6 { margin: 10pt 0 6pt 0; }
  p { margin: 0 0 8pt 0; }
  ul { margin: 0 0 8pt 24pt; }
  pre { background: #f7f7f7; padding: 8pt; white-space: pre-wrap; border: 1px solid #ddd; }
  code { font-family: Consolas, monospace; font-size: 12pt; }
  @page { size: A4; margin: 2cm; }
</style>
'@

$htmlFull = "<html><head><meta charset='utf-8'/>$style</head><body>$htmlBody</body></html>"

# Save HTML
[System.IO.File]::WriteAllText($htmlPath, $htmlFull, [System.Text.Encoding]::UTF8)

# Convert HTML -> DOCX via Word COM automation
$word = $null
try {
  $word = New-Object -ComObject Word.Application
  $word.Visible = $false
  $doc = $word.Documents.Open($htmlPath)
  $wdFormatXMLDocument = 12
  $doc.SaveAs2($DocxPath, $wdFormatXMLDocument)
  $doc.Close()
}
finally {
  if ($word -ne $null) { $word.Quit() | Out-Null }
}

Write-Host "DOCX created at: $DocxPath"
