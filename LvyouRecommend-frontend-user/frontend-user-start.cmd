for %%i in ("%~dp0..\..\.runtime\node-v22.22.0-win-x64") do call set "PATH=%%~fi;%%PATH%%" & npm i --registry=https://registry.npmmirror.com & npm run dev
