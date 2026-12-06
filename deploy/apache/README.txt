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
Do not use 127.0.0.1 for cross-laptop communication.
