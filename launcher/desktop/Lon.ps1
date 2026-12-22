param([switch]$Check)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName PresentationFramework
$project=Split-Path (Split-Path $PSScriptRoot)
$gameDir=Join-Path $project 'run'
$settings=Join-Path $PSScriptRoot 'preferences.json'
$preferences=@{Offline=$false;Minimize=$false}
if(Test-Path $settings){$preferences=Get-Content $settings -Raw | ConvertFrom-Json -AsHashtable}
$window=[Windows.Markup.XamlReader]::Parse((Get-Content "$PSScriptRoot/Lon.xaml" -Raw))
foreach($name in 'Logo','Atom','Menu','Options','Cards','Play','Status','Last','Details','Home','Activity','Heading','Folder','Page','Dot'){
    Set-Variable -Name "ui$name" -Value $window.FindName($name)
}
$image=[Windows.Media.Imaging.BitmapImage]::new([uri](Resolve-Path "$PSScriptRoot/../assets/lon-icon.png").Path)
$uiLogo.Source=$uiAtom.Source=$window.Icon=$image
if([Windows.SystemParameters]::ClientAreaAnimation){
    $animation=[Windows.Media.Animation.DoubleAnimation]::new(-5,5,[Windows.Duration]::new([timespan]::FromSeconds(6)))
    $animation.AutoReverse=$true
    $animation.RepeatBehavior=[Windows.Media.Animation.RepeatBehavior]::Forever
    $animation.EasingFunction=[Windows.Media.Animation.SineEase]::new()
    $animation.EasingFunction.EasingMode='EaseInOut'
    $uiAtom.RenderTransform.BeginAnimation([Windows.Media.RotateTransform]::AngleProperty,$animation)
}
$pages='Home','Mods','Worlds','Screenshots','Activity','Settings'
$paths='.','mods','saves','screenshots','logs','config'
$icons=0xE80F,0xE74C,0xE774,0xE91B,0xE9D9,0xE713
$navigation=@()
$historyList=[Collections.Generic.List[string]]::new()
$script:client=$null
function New-LonText($label,$size=14,$color='#E6ECF5'){
    $t=[Windows.Controls.TextBlock]::new()
    $t.Text=$label
    $t.FontSize=$size
    $t.Foreground=$color
    $t.TextTrimming='CharacterEllipsis'
    $t.Margin='4,5'
    $t
}
function Get-LonItems($index){
    $path=Join-Path $gameDir $paths[$index]
    if(!(Test-Path $path)){return}
    Get-ChildItem -LiteralPath $path | Where-Object {
        switch($index){
            1 {$_.Extension -eq '.jar'}
            2 {$_.PSIsContainer -and (Test-Path (Join-Path $_.FullName 'level.dat'))}
            3 {$_.Extension -in '.png','.jpeg','.jpg'}
        }
    } | Sort-Object LastWriteTime -Descending
}
function New-LonLink($index,$card){
    $button=[Windows.Controls.Button]::new()
    $button.Tag=$index
    $button.Margin='0,2'
    $button.HorizontalContentAlignment='Left'
    $stack=[Windows.Controls.StackPanel]::new()
    $stack.Orientation='Horizontal'
    $symbol=New-LonText ([char]$icons[$index]) 18 '#83DFFF'
    $symbol.FontFamily='Segoe MDL2 Assets'
    [void]$stack.Children.Add($symbol)
    [void]$stack.Children.Add((New-LonText $pages[$index]))
    $button.Content=$stack
    if($card){
        $body=[Windows.Controls.StackPanel]::new()
        $button.Content=$body
        [void]$body.Children.Add($stack)
        [void]$body.Children.Add((New-LonText (@(Get-LonItems $index).Count) 25))
        $button.Margin='5,0'
        $button.Background='#1D232C'
    }
    $button.Add_Click({Show-LonPage $this.Tag})
    $button
}
function Show-LonPage([int]$index){
    $script:current=$index
    $uiHeading.Text=$pages[$index]
    for($i=0;$i -lt 6;$i++){
        $navigation[$i].Background=if($index -eq $i){'#284052'}else{'Transparent'}
    }
    $uiDetails.Children.Clear()
    $uiHome.Visibility=if($index){'Collapsed'}else{'Visible'}
    $uiDetails.Visibility=if($index){'Visible'}else{'Collapsed'}
    $uiPage.Parent.ScrollToTop()
    if([Windows.SystemParameters]::ClientAreaAnimation){
        $uiPage.BeginAnimation([Windows.UIElement]::OpacityProperty,[Windows.Media.Animation.DoubleAnimation]::new(.4,1,[Windows.Duration]::new([timespan]::FromMilliseconds(180))))
    }
    if(!$index){
        $uiCards.Children.Clear()
        foreach($n in 1..3){[void]$uiCards.Children.Add((New-LonLink $n $true))}
    }elseif($index -le 3){
        $items=@(Get-LonItems $index)
        if(!$items.Count){[void]$uiDetails.Children.Add((New-LonText 'This folder is empty.'))}
        foreach($item in $items){
            $b=[Windows.Controls.Button]::new()
            $b.HorizontalContentAlignment='Left'
            $b.Margin='0,3'
            $b.Content=New-LonText ($item.LastWriteTime.ToString('dd MMM yyyy')+'       '+$item.Name)
            $b.Tag=$item.FullName
            $b.ToolTip='Show in File Explorer'
            $b.Add_Click({Start-Process explorer.exe -ArgumentList ('/select,"'+$this.Tag+'"')})
            [void]$uiDetails.Children.Add($b)
        }
    }elseif($index -eq 4){
        if(!$historyList.Count){[void]$uiDetails.Children.Add((New-LonText 'Launch Minecraft to see progress here.'))}
        foreach($line in $historyList){[void]$uiDetails.Children.Add((New-LonText $line))}
    }else{
        [void]$uiDetails.Children.Add((New-LonText 'Launch preferences' 20))
        foreach($key in 'Offline','Minimize'){
            $box=[Windows.Controls.CheckBox]::new()
            $box.Content=if($key -eq 'Offline'){'Use cached Gradle dependencies only'}else{'Minimize when launching Minecraft'}
            $box.IsChecked=$preferences[$key]
            $box.Tag=$key
            $box.Foreground='White'
            $box.Margin='4,18'
            $box.Add_Click({$preferences[$this.Tag]=$this.IsChecked; $preferences | ConvertTo-Json | Set-Content $settings})
            [void]$uiDetails.Children.Add($box)
        }
        [void]$uiDetails.Children.Add((New-LonText $gameDir 13 '#98AABD'))
        [void]$uiDetails.Children.Add((New-LonText 'gradlew.bat runClient' 13 '#98AABD'))
    }
}
function Set-LonStatus($msg){
    $uiStatus.Text=$msg
    $uiLast.Text=(Get-Date -Format HH:mm:ss)+'     '+$msg
    $historyList.Insert(0,$uiLast.Text)
    if($current -eq 4){Show-LonPage 4}
}
foreach($i in 0..4){
    $link=New-LonLink $i $false
    $navigation+=$link
    [void]$uiMenu.Children.Add($link)
}
$navigation+=$uiOptions
$uiOptions.Add_Click({Show-LonPage 5})
$uiActivity.Add_Click({Show-LonPage 4})
$uiFolder.Add_Click({
    $folder=Join-Path $gameDir $paths[$current]
    [void][IO.Directory]::CreateDirectory($folder)
    Start-Process explorer.exe -ArgumentList ('"'+$folder+'"')
})
$timer=[Windows.Threading.DispatcherTimer]::new()
$timer.Interval=[timespan]::FromMilliseconds(850)
$log=Join-Path $gameDir 'logs/latest.log'
$timer.Add_Tick({
    if($client.HasExited){
        $timer.Stop()
        $uiPlay.IsEnabled=$true
        $uiPlay.Content='▶    Play'
        $uiDot.Fill=if($client.ExitCode){'#FF8181'}else{'#65E7AB'}
        if($client.ExitCode){Set-LonStatus ('Launch failed · Exit '+$client.ExitCode+' · See Activity → Open folder')}
        else{Set-LonStatus 'Ready to play'}
        $client.Dispose()
        $script:client=$null
        $window.WindowState='Normal'
    }elseif($uiPlay.Content -ne 'Running' -and (Test-Path $log) -and (Get-Item $log).LastWriteTime -gt $started){
        if(Get-Content $log -Tail 250 -ErrorAction SilentlyContinue | Select-String 'Using graphics device:|Created: .*atlas'){
            $uiPlay.Content='Running'
            Set-LonStatus 'Minecraft is running'
        }
    }
})
function Start-LonGame {
    $arguments='/d /c gradlew.bat runClient --console=plain -I launcher\desktop\resources.gradle'
    if($preferences.Offline -or $Check){$arguments+=' --offline'}
    if($Check){$arguments+=' --dry-run'}
    $script:started=Get-Date
    $script:client=Start-Process -FilePath $env:ComSpec -ArgumentList $arguments -WorkingDirectory $project -WindowStyle Hidden -PassThru
    if($Check){$client.WaitForExit();exit $client.ExitCode}
    $uiPlay.IsEnabled=$false
    $uiPlay.Content='Launching…'
    $uiDot.Fill='#7CE1FF'
    Set-LonStatus 'Starting Minecraft · Gradle runClient'
    $timer.Start()
    if($preferences.Minimize){$window.WindowState='Minimized'}
}
$uiPlay.Add_Click({Start-LonGame})
$window.Add_Closing({if($client){$_.Cancel=$true;$window.WindowState='Minimized'}})
Show-LonPage 0
if($Check){foreach($n in 1..5){Show-LonPage $n};Start-LonGame}
$lock=[Threading.Mutex]::new($false,'Local\LonDesktopLauncher')
if($lock.WaitOne(0)){
    try{[void]$window.ShowDialog()}finally{$lock.ReleaseMutex()}
}else{[void][Windows.MessageBox]::Show('Lon Client launcher is already open.','Lon Client')}
$lock.Dispose()
