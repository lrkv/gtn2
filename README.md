cd gtn

git init
git submodule add https://github.com/jub77/grafikon.git libs/grafikon


cd gtn-client
npm install
npm run build
cd ..

gradlew.bat :gtn-server:installDist
gtn-server\build\install\gtn-server\bin\gtn-server.bat gtn.properties


<http://localhost:8080/>.
