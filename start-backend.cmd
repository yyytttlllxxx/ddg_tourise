@echo off
setlocal

pushd "%~dp0" >nul
for /f "tokens=2 delims=: " %%A in ('chcp') do set "OLD_CP=%%A"
chcp 65001 >nul

set "RUNTIME_DIR=..\.runtime"
set "EXIT_CODE=1"

set "JAVA_HOME="
for /d %%D in ("%RUNTIME_DIR%\jdk*") do (
    if exist "%%D\bin\java.exe" (
        set "JAVA_HOME=%%D"
        goto :java_found
    )
)

:java_found
if not defined JAVA_HOME (
    echo [ERROR] JDK not found under "%RUNTIME_DIR%".
    goto :end
)

set "MAVEN_HOME="
for /d %%D in ("%RUNTIME_DIR%\apache-maven-*") do (
    if exist "%%D\bin\mvn.cmd" (
        set "MAVEN_HOME=%%D"
        goto :maven_found
    )
)

:maven_found
if not defined MAVEN_HOME (
    echo [ERROR] Maven not found under "%RUNTIME_DIR%".
    goto :end
)

set "MAVEN_REPO=.m2\repository"
if not exist "%MAVEN_REPO%" mkdir "%MAVEN_REPO%"

set "JAVA_TOOL_OPTIONS=%JAVA_TOOL_OPTIONS% -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8"
set "MAVEN_OPTS=%MAVEN_OPTS% -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8"

call "%MAVEN_HOME%\bin\mvn.cmd" -nsu -Dmaven.repo.local="%MAVEN_REPO%" spring-boot:run %*
set "EXIT_CODE=%ERRORLEVEL%"

:end
if defined OLD_CP chcp %OLD_CP% >nul
popd >nul
exit /b %EXIT_CODE%
