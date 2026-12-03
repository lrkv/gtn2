cd gtn
REM jen poprvé (z archivu): založit repozitář a připojit Grafikon
git init
git submodule add https://github.com/jub77/grafikon.git libs/grafikon
REM po naklonování hotového repozitáře místo toho: git submodule update --init

cd gtn-client
npm install
npm run build
cd ..

gradlew.bat :gtn-server:installDist
gtn-server\build\install\gtn-server\bin\gtn-server.bat gtn.properties


<http://localhost:8080/>.