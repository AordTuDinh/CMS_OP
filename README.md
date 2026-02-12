# Dockerless method:
```bash
# Restart service:
./restart.sh

# View log files:
./viewlog.sh
```

# Docker method:
```bash
# One time only: Build & start proxy, blue and green services
nginx/deploy-init.sh

# RECOMMENDED: Restart (zero downtime):
nginx/deploy.sh

# View realtime logs
./docker-logs.sh one-api-nginx

# NOT RECOMMENDED: Build image & run (without Blue-Green deployment):
docker-compose up -d
```
