# VMS Deployment Guide - Production Security Configuration

## Overview

This guide covers deploying the Vendor Management System (VMS) with all US 01 security requirements enforced, including HTTPS, configurable password policies, and session management.

## Prerequisites

- Java 17+
- Node.js 18+
- MySQL 8.0+
- Nginx or Apache (for HTTPS termination)
- SSL/TLS certificate (Let's Encrypt recommended)

## Backend Deployment

### 1. Environment Variables

Create a `.env` file or set system environment variables:

```bash
# Database
DB_USERNAME=vms_user
DB_PASSWORD=<strong-password>

# JWT Secret (generate with: openssl rand -base64 64)
JWT_SECRET=<your-base64-encoded-secret>

# SMTP Configuration
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-email@company.com
SMTP_PASSWORD=<app-specific-password>
MAIL_FROM=no-reply@vms.company.com

# Application
APP_BASE_URL=https://vms.company.com
CORS_ORIGINS=https://vms.company.com
UPLOAD_DIR=/var/vms/uploads
```

### 2. Database Setup

```sql
-- Create database
CREATE DATABASE vms_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Create user
CREATE USER 'vms_user'@'localhost' IDENTIFIED BY '<strong-password>';
GRANT ALL PRIVILEGES ON vms_db.* TO 'vms_user'@'localhost';
FLUSH PRIVILEGES;

-- Run migrations (Hibernate will create tables on first run)
```

### 3. Build and Run

```bash
cd backend

# Build
mvn clean package -DskipTests

# Run with production profile
java -jar target/vms-backend-1.0.0.jar --spring.profiles.active=prod

# Or with environment variables
export SPRING_PROFILES_ACTIVE=prod
export DB_USERNAME=vms_user
export DB_PASSWORD=<password>
export JWT_SECRET=<secret>
java -jar target/vms-backend-1.0.0.jar
```

### 4. Systemd Service (Linux)

Create `/etc/systemd/system/vms-backend.service`:

```ini
[Unit]
Description=VMS Backend Service
After=network.target mysql.service

[Service]
Type=simple
User=vms
WorkingDirectory=/opt/vms
EnvironmentFile=/opt/vms/.env
ExecStart=/usr/bin/java -jar /opt/vms/vms-backend-1.0.0.jar --spring.profiles.active=prod
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

Enable and start:

```bash
sudo systemctl enable vms-backend
sudo systemctl start vms-backend
sudo systemctl status vms-backend
```

## Frontend Deployment

### 1. Build

```bash
cd frontend

# Set production API URL
echo "VITE_API_BASE=https://api.vms.company.com" > .env.production

# Build
npm run build
```

### 2. Deploy Static Files

The build output is in `frontend/dist/`. Deploy to:

- Nginx/Apache
- AWS S3 + CloudFront
- Netlify/Vercel
- Any static hosting service

## HTTPS Configuration

### Option 1: Nginx Reverse Proxy (Recommended)

Install Nginx and Certbot:

```bash
sudo apt update
sudo apt install nginx certbot python3-certbot-nginx
```

Create `/etc/nginx/sites-available/vms`:

```nginx
# Redirect HTTP to HTTPS
server {
    listen 80;
    server_name vms.company.com;
    return 301 https://$server_name$request_uri;
}

# HTTPS configuration
server {
    listen 443 ssl http2;
    server_name vms.company.com;

    # SSL certificates (managed by Certbot)
    ssl_certificate /etc/letsencrypt/live/vms.company.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/vms.company.com/privkey.pem;

    # SSL configuration
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    ssl_prefer_server_ciphers on;

    # HSTS
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;

    # Security headers
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;

    # Frontend (static files)
    location / {
        root /var/www/vms/frontend;
        try_files $uri $uri/ /index.html;

        # Cache static assets
        location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2|ttf|eot)$ {
            expires 1y;
            add_header Cache-Control "public, immutable";
        }
    }

    # Backend API
    location /api/ {
        proxy_pass http://localhost:8081;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection 'upgrade';
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_cache_bypass $http_upgrade;

        # Timeouts
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
    }

    # File uploads
    client_max_body_size 10M;
}
```

Enable site and get SSL certificate:

```bash
sudo ln -s /etc/nginx/sites-available/vms /etc/nginx/sites-enabled/
sudo nginx -t
sudo certbot --nginx -d vms.company.com
sudo systemctl reload nginx
```

### Option 2: Apache Reverse Proxy

Install Apache and Certbot:

```bash
sudo apt install apache2 certbot python3-certbot-apache
sudo a2enmod ssl proxy proxy_http headers rewrite
```

Create `/etc/apache2/sites-available/vms.conf`:

```apache
<VirtualHost *:80>
    ServerName vms.company.com
    Redirect permanent / https://vms.company.com/
</VirtualHost>

<VirtualHost *:443>
    ServerName vms.company.com

    SSLEngine on
    SSLCertificateFile /etc/letsencrypt/live/vms.company.com/fullchain.pem
    SSLCertificateKeyFile /etc/letsencrypt/live/vms.company.com/privkey.pem

    # Security headers
    Header always set Strict-Transport-Security "max-age=31536000; includeSubDomains"
    Header always set X-Frame-Options "SAMEORIGIN"
    Header always set X-Content-Type-Options "nosniff"

    # Frontend
    DocumentRoot /var/www/vms/frontend
    <Directory /var/www/vms/frontend>
        Options -Indexes +FollowSymLinks
        AllowOverride All
        Require all granted

        RewriteEngine On
        RewriteBase /
        RewriteRule ^index\.html$ - [L]
        RewriteCond %{REQUEST_FILENAME} !-f
        RewriteCond %{REQUEST_FILENAME} !-d
        RewriteRule . /index.html [L]
    </Directory>

    # Backend API
    ProxyPass /api/ http://localhost:8081/api/
    ProxyPassReverse /api/ http://localhost:8081/api/
    ProxyPreserveHost On
</VirtualHost>
```

Enable and get certificate:

```bash
sudo a2ensite vms
sudo certbot --apache -d vms.company.com
sudo systemctl reload apache2
```

## Security Configuration

### Password Policy

Edit `backend/src/main/resources/application-prod.properties`:

```properties
# Customize password requirements
app.security.password.min-length=12
app.security.password.require-uppercase=true
app.security.password.require-lowercase=true
app.security.password.require-digit=true
app.security.password.require-special=true
```

### Session Timeout

```properties
# Idle timeout (minutes)
app.security.idle-timeout-minutes=30

# JWT expiration (milliseconds)
jwt.access-token.expiration=3600000    # 1 hour
jwt.refresh-token.expiration=86400000  # 24 hours
```

### Account Lockout

```properties
# Failed login attempts before lockout
app.security.max-failed-attempts=5
```

## Monitoring and Logging

### Application Logs

```bash
# View logs
sudo journalctl -u vms-backend -f

# Or if using file logging
tail -f /var/log/vms/application.log
```

### Security Monitoring

Monitor these metrics:

- Failed login attempts
- Account lockouts
- Password reset requests
- Session timeouts
- API 401/403 errors

### Health Checks

```bash
# Backend health
curl https://vms.company.com/api/actuator/health

# Check SSL certificate
openssl s_client -connect vms.company.com:443 -servername vms.company.com
```

## Backup and Recovery

### Database Backup

```bash
# Daily backup script
#!/bin/bash
BACKUP_DIR="/var/backups/vms"
DATE=$(date +%Y%m%d_%H%M%S)
mysqldump -u vms_user -p vms_db | gzip > "$BACKUP_DIR/vms_db_$DATE.sql.gz"

# Keep only last 30 days
find $BACKUP_DIR -name "vms_db_*.sql.gz" -mtime +30 -delete
```

Add to crontab:

```bash
0 2 * * * /opt/vms/backup.sh
```

### File Uploads Backup

```bash
# Backup uploads directory
rsync -av /var/vms/uploads/ /var/backups/vms/uploads/
```

## Troubleshooting

### HTTPS Not Working

1. Check certificate:

   ```bash
   sudo certbot certificates
   ```

2. Verify Nginx/Apache config:

   ```bash
   sudo nginx -t
   # or
   sudo apache2ctl configtest
   ```

3. Check firewall:
   ```bash
   sudo ufw status
   sudo ufw allow 443/tcp
   ```

### Backend Not Starting

1. Check logs:

   ```bash
   sudo journalctl -u vms-backend -n 100
   ```

2. Verify environment variables:

   ```bash
   sudo systemctl show vms-backend | grep Environment
   ```

3. Test database connection:
   ```bash
   mysql -u vms_user -p -h localhost vms_db
   ```

### Session Timeout Issues

1. Verify frontend and backend timeout match
2. Check browser console for idle timeout warnings
3. Ensure JWT expiration >= idle timeout

## Security Checklist

- [ ] HTTPS enforced (HTTP redirects to HTTPS)
- [ ] SSL certificate valid and auto-renewing
- [ ] Strong JWT secret (64+ characters, base64)
- [ ] Database credentials secured
- [ ] SMTP credentials secured
- [ ] Password policy configured
- [ ] Session timeout enabled
- [ ] Account lockout enabled
- [ ] Audit logging enabled
- [ ] File upload limits set
- [ ] CORS origins restricted
- [ ] Swagger UI disabled in production
- [ ] H2 console disabled
- [ ] Security headers configured
- [ ] Firewall rules configured
- [ ] Regular backups scheduled
- [ ] Monitoring and alerting setup

## Support

For issues or questions:

- Check logs: `/var/log/vms/application.log`
- Review audit logs in database
- Contact system administrator
