@REM Maven Wrapper script for Windows
@REM Adapted from https://github.com/apache/maven-wrapper

@echo off
setlocal

set MAVEN_PROJECTBASEDIR=%~dp0
set WRAPPER_JAR="%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"
set WRAPPER_PROPERTIES="%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.properties"

if exist %WRAPPER_JAR% goto runWrapper
echo Maven Wrapper JAR not found. Please run: mvn wrapper:wrapper
exit /b 1

:runWrapper
java -jar %WRAPPER_JAR% %*
