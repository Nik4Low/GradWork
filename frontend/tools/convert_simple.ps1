param(
  [Parameter(Mandatory=$true)][string]$MarkdownPath,
  [Parameter(Mandatory=$true)][string]$DocxPath
)

# Resolve paths
$md = Resolve-Path -LiteralPath $MarkdownPath
$docxDir = Split-Path -Path $DocxPath -Parent
if (-not (Test-Path -LiteralPath $docxDir)) { New-Item -ItemType Directory -Force -Path $docxDir | Out-Null }
$htmlPath = [System.IO.Path]::ChangeExtension($DocxPath, 'html')

# Read Markdown (no complex parsing here; wrap as preformatted to avoid parser issues)
$mdContent = Get-Content -LiteralPath $md -Raw -Encoding UTF8

# Very safe HTML wrapper (preformatted)
$style = @'
<style>
  body { font-family: "Times New Roman", serif; font-size: 14pt; line-height: 1.5; }
  pre { white-space: pre-wrap; font-family: "Times New Roman", serif; font-size: 14pt; }
  @page { size: A4; margin: 2cm; }
</style>
'@
$htmlFull = "<html><head><meta charset='utf-8'/>$style</head><body><pre>" + [System.Web.HttpUtility]::HtmlEncode($mdContent) + "</pre></body></html>"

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
