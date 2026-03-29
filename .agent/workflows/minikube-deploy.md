---
description: Deploy CineSurfer to Minikube with all dependencies
---

# Deploy to Minikube

## Prerequisites
- Minikube installed
- Helm installed
- Docker Desktop running
- MySQL running locally with `cinesurfer` and `keycloak` databases

## Steps

1. Start Minikube with adequate resources:
```powershell
minikube start --cpus=4 --memory=8192 --driver=docker
```

2. Enable required addons:
```powershell
minikube addons enable ingress
minikube addons enable storage-provisioner
```

3. (Optional) Mount media drives - run each in a separate terminal:
```powershell
minikube mount D:/:/mnt/drive-d
# Repeat for other drives as needed
```

4. Point shell to Minikube's Docker daemon:
```powershell
minikube docker-env | Invoke-Expression
```

// turbo
5. Build the application JAR:
```powershell
mvn clean package -DskipTests
```

// turbo
6. Build the Docker image:
```powershell
docker build -t cinesurfer:latest .
```

7. Deploy with Helm:
```powershell
cd k8s
helm upgrade --install cinesurfer ./cinesurfer -f cinesurfer/values-dev.yaml
```

// turbo
8. Watch pods starting:
```powershell
kubectl get pods -n cinesurfer -w
```

## Access Services

Add hosts entry (run PowerShell as admin):
```powershell
Add-Content -Path C:\Windows\System32\drivers\etc\hosts -Value "$(minikube ip) cinesurfer.local"
```

Or access directly via:
```powershell
minikube service cinesurfer-app -n cinesurfer
```

## Services Deployed
| Service | Port | Description |
|---------|------|-------------|
| CineSurfer App | 8080 | Main application |
| Redis | 6379 | Caching |
| Kafka | 9092 | Event streaming |
| Zookeeper | 2181 | Kafka coordination |
| Keycloak | 8290 | Authentication |
| Prometheus | 9090 | Metrics |
| Grafana | 3000 | Dashboards (admin/admin123) |
| Jaeger | 16686 | Tracing UI |

## Troubleshooting

Check pod logs:
```powershell
kubectl logs -f deployment/cinesurfer-app -n cinesurfer
```

Describe failing pod:
```powershell
kubectl describe pod <pod-name> -n cinesurfer
```

Uninstall and start fresh:
```powershell
helm uninstall cinesurfer -n cinesurfer
```
