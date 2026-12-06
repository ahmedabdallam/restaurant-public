Fraud-Simple Backend Deployment

1. Install JDK 17+ and set JAVA_HOME.
2. Configure environment variables and/or config\application.yml.
3. Keep secrets outside this folder and out of source control.
4. Run start.bat.

The standalone JAR is login-monitor.jar. The external configuration is in config\application.yml.

LDAP configuration:
- Set APP_LDAP_ENABLED=true or app.ldap.enabled=true.
- Set app.ldap.url to ldaps://host:636.
- Set app.ldap.search-base to the LDAP search base.
- Set app.ldap.user-search-filter, for example (uid={0}), or configure userDnTemplate.
- Do not use ldap://; certificate verification is required.
- Use start.bat from this folder so it loads config\application.yml with an absolute path.
