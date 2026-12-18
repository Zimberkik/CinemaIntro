Set objShell = WScript.CreateObject("WScript.Shell")
videoName = "pvp189.mp4"
If WScript.Arguments.Count > 0 Then
    videoName = WScript.Arguments(0)
End If
objShell.CurrentDirectory = "C:\3rd_era\MC trailers"
command = """C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot\bin\javaw.exe"" -jar CinemaIntro.jar " & videoName
objShell.Run command, 0, True