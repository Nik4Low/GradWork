param(
    [Parameter(Mandatory=$true)]
    [string]$DocPath
)

$ErrorActionPreference = 'Stop'

function Convert-CmToPoints([double]$cm) {
    return $cm * 28.3464567
}

function Get-HeadingStyle($doc, [int]$level) {
    $en = "Heading $level"
    $ru = "Заголовок $level"
    $style = $null
    try { $style = $doc.Styles.Item($en) } catch { }
    if (-not $style) { try { $style = $doc.Styles.Item($ru) } catch { } }
    if (-not $style) { return $en } else { return $style }
}

# Resolve full path and create backup
$fullPath = [IO.Path]::GetFullPath($DocPath)
if (-not (Test-Path -LiteralPath $fullPath)) {
    throw "File not found: $fullPath"
}
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backupPath = [IO.Path]::Combine([IO.Path]::GetDirectoryName($fullPath), ([IO.Path]::GetFileNameWithoutExtension($fullPath) + ".backup.$timestamp" + [IO.Path]::GetExtension($fullPath)))
Copy-Item -LiteralPath $fullPath -Destination $backupPath -Force
Write-Output "Backup: $backupPath"

# Start Word
$word = $null
$doc = $null
try {
    Write-Output "Starting Word and opening: $fullPath"
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $doc = $word.Documents.Open($fullPath)

    # Page setup per ГОСТ-like defaults
    $section = $doc.Sections.Item(1)
    $ps = $section.PageSetup
    $ps.TopMargin = Convert-CmToPoints 2.0
    $ps.BottomMargin = Convert-CmToPoints 2.0
    $ps.LeftMargin = Convert-CmToPoints 3.0
    $ps.RightMargin = Convert-CmToPoints 1.5
    Write-Output "Applied page margins."

    # Apply base paragraph formatting to whole document
    $rng = $doc.Content
    $rng.WholeStory()
    $rng.ParagraphFormat.Alignment = 3         # Justify
    $rng.ParagraphFormat.LineUnitBefore = 0
    $rng.ParagraphFormat.LineUnitAfter = 0
    $rng.ParagraphFormat.SpaceBefore = 0
    $rng.ParagraphFormat.SpaceAfter = 0
    $rng.ParagraphFormat.LineSpacingRule = 1   # 1.5 lines
    $rng.ParagraphFormat.LineSpacing = 18
    $rng.ParagraphFormat.FirstLineIndent = Convert-CmToPoints 1.25

    # Font settings
    $rng.Font.Name = 'Times New Roman'
    $rng.Font.Size = 14
    Write-Output "Applied base font and paragraph settings."

    # Map common Russian headings to Heading styles
    $heading1 = @(
        'Введение',
        'Цели и задачи практики',
        'Цель и задачи практики',
        'Место прохождения практики',
        'Содержание выполненных работ',
        'Описание выполненных задач',
        'Заключение',
        'Список литературы',
        'Приложения'
    )

    $heading2 = @(
        'Описание организации',
        'Стек технологий',
        'План работ',
        'Результаты',
        'Анализ проделанной работы'
    )

    $h1Style = Get-HeadingStyle -doc $doc -level 1
    $h2Style = Get-HeadingStyle -doc $doc -level 2

    function Set-HeadingStyle($texts, $styleObj) {
        foreach ($t in $texts) {
            $findRange = $doc.Content.Duplicate
            $null = $findRange.Find.Execute($t, $true, $true, $false, $false, $false, 1, $true, $false, $null, 2)
            while ($findRange.Find.Found) {
                $p = $findRange.Paragraphs.First
                if ($p -ne $null) {
                    $p.Range.set_Style($styleObj)
                }
                $findRange.Collapse(0) | Out-Null
                $null = $findRange.Find.Execute($t, $true, $true, $false, $false, $false, 1, $true, $false, $null, 2)
            }
        }
    }

    Set-HeadingStyle -texts $heading1 -styleObj $h1Style
    Set-HeadingStyle -texts $heading2 -styleObj $h2Style
    Write-Output "Applied heading styles."

    # Remove existing TOCs and insert a new one at top
    for ($i = $doc.TablesOfContents.Count; $i -ge 1; $i--) { $doc.TablesOfContents.Item($i).Delete() }

    $start = $doc.Range(0,0)
    $start.InsertBefore("Содержание\r")
    $start.ParagraphFormat.Alignment = 1 # Center for the title
    $start.set_Style($h1Style)
    $start = $doc.Range($start.End, $start.End)

    $toc = $doc.TablesOfContents.Add($start, $true, 1, 3, $true, $null, $true, $true, $true, $true)
    $toc.TabLeader = 2
    $toc.UseHyperlinks = $true
    $toc.RightAlignPageNumbers = $true
    $toc.LowerHeadingLevel = 1
    $toc.UpperHeadingLevel = 3

    $doc.Fields.Update()
    Write-Output "Inserted TOC."

    $doc.Save()
    Write-Output "Saved document."
}
catch {
    Write-Output ("ERROR: " + $_.Exception.Message)
    if ($_.Exception.InnerException) { Write-Output ("INNER: " + $_.Exception.InnerException.Message) }
    throw
}
finally {
    if ($doc -ne $null) { try { $doc.Close() } catch { } }
    if ($word -ne $null) { try { $word.Quit() } catch { } }
}

Write-Output "Formatted: $fullPath"
Write-Output "Backup:    $backupPath"
