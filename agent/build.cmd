@echo off
rem Compile avec le compilateur C# fourni par Windows : ni SDK ni Visual Studio requis.
cd /d "%~dp0"
if not exist bin mkdir bin
"%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /optimize /warn:4 /warnaserror /platform:anycpu /out:bin\HelpDeskAgent.exe ^
  /r:System.Configuration.dll /r:System.Management.dll /r:System.Net.Http.dll /r:System.Web.Extensions.dll /r:System.Windows.Forms.dll *.cs
if errorlevel 1 exit /b 1
copy /y App.config bin\HelpDeskAgent.exe.config >nul
rem Copie proposee en telechargement sur la page My computer
if not exist ..\src\main\resources\agent mkdir ..\src\main\resources\agent
copy /y bin\HelpDeskAgent.exe ..\src\main\resources\agent\ >nul || exit /b 1
echo Built bin\HelpDeskAgent.exe
