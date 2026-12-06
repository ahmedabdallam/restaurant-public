Apache Deployment Package

The frontend is prebuilt and does not require Node.js or Vite.
It must be served from Apache over HTTP/HTTPS and proxy /api to the Spring Boot JAR.

Requirements:
- Apache 2.4 for Windows
- Backend JAR running on 127.0.0.1:8080
- mod_proxy and mod_proxy_http enabled

Installation:
1. Copy this folder's htdocs/fraud-simple directory into <Apache24>/htdocs/fraud-simple.
2. Copy httpd-fraud-simple.conf into <Apache24>/conf/extra/.
3. Edit httpd-fraud-simple.conf if Apache or the backend uses another host/port.
4. Add this line to <Apache24>/conf/httpd.conf:
   Include conf/extra/httpd-fraud-simple.conf
5. Enable these modules in httpd.conf:
   LoadModule proxy_module modules/mod_proxy.so
   LoadModule proxy_http_module modules/mod_proxy_http.so
6. Restart Apache.
7. Open http://localhost/fraud-simple/ or the Apache server hostname.

If your backend is on another machine, replace 127.0.0.1:8080 with that machine's reachable IP.
For a cross-laptop Apache setup, httpd-fraud-simple.conf must use the backend laptop/server IP, not 127.0.0.1.

Cross-domain/network deployment:
- The Apache laptop and backend laptop must share DNS/VPN routing or be in the same network.
- Test backend reachability from the Apache laptop: curl.exe -k http://BACKEND_HOST:8080/api/auth/me
- Test port reachability: Test-NetConnection BACKEND_HOST -Port 8080
- Allow TCP 8080 through the backend Windows firewall.
- Keep JAR and MySQL on the same deployment network.
- The Apache laptop must also be able to reach the MySQL host at 172.21.64.41:3306 only if the JAR runs on the Apache laptop.
Do not use 127.0.0.1 for cross-laptop communication.
