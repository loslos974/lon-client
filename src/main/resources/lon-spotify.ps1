$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing
$mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$props = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
$streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime]
$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Length -eq 1 -and $_.GetGenericArguments().Length -eq 1
} | Select-Object -First 1
function Wait-MediaResult($op, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    if (!$task.Wait(3000)) { throw 'Media timeout' }
    $task.Result
}
$manager = Wait-MediaResult ($mgr::RequestAsync()) $mgr
$last = ''
while ($null -ne ($cmd = [Console]::ReadLine())) {
    try {
        $session = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -match 'Spotify' } | Select-Object -First 1
        if (!$session) { $last = ''; [Console]::WriteLine('{}'); continue }
        switch ($cmd) {
            '0' { $null = Wait-MediaResult ($session.TrySkipPreviousAsync()) ([bool]) }
            '1' { $null = Wait-MediaResult ($session.TryTogglePlayPauseAsync()) ([bool]) }
            '2' { $null = Wait-MediaResult ($session.TrySkipNextAsync()) ([bool]) }
        }
        $meta = Wait-MediaResult ($session.TryGetMediaPropertiesAsync()) $props
        $line = $session.GetTimelineProperties()
        $playing = $session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'
        $pos = $line.Position.TotalSeconds
        if ($playing) { $pos += ([DateTimeOffset]::Now - $line.LastUpdatedTime).TotalSeconds }
        $title = $meta.Title + ' - ' + $meta.Artist
        $data = @{title=$title; playing=$playing; pos=$pos; duration=$line.EndTime.TotalSeconds}
        if ($title -ne $last -and $meta.Thumbnail) {
            try {
                $stream = Wait-MediaResult ($meta.Thumbnail.OpenReadAsync()) $streamType
                $reader = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)
                $img = [System.Drawing.Image]::FromStream($reader)
                $bitmap = [System.Drawing.Bitmap]::new($img,128,128)
                $buffer = [System.IO.MemoryStream]::new()
                $bitmap.Save($buffer,[System.Drawing.Imaging.ImageFormat]::Png)
                $data.cover = [Convert]::ToBase64String($buffer.ToArray())
                $last = $title
            } catch {} finally {
                foreach ($part in @($buffer,$bitmap,$img,$reader)) { if ($part) { $part.Dispose() } }
            }
        }
        [Console]::WriteLine((ConvertTo-Json $data -Compress))
    } catch { $last=''; [Console]::WriteLine('{}') }
}
