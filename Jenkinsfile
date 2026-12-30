pipeline {
  agent any

  options {
    disableConcurrentBuilds()
    skipDefaultCheckout()   // pull dilakukan di stage pertama
  }

  parameters {
    string(name: 'IMAGE_TAG', defaultValue: '', trim: true,
           description: 'Tag image. Kosongin = pakai nomor build')
    choice(name: 'STAGING_NS',
           choices: ['staging', 'dev', 'qa'],
           description: 'Pilih namespace Kubernetes untuk Staging')
    choice(name: 'PROD_NS',
           choices: ['production', 'default'],
           description: 'Pilih namespace Kubernetes untuk Production')
  }

  environment {
    IMAGE         = "bni-revive"
    TAG           = "${params.IMAGE_TAG ?: env.BUILD_NUMBER}"
    STAGING_NS    = "${params.STAGING_NS}"
    PROD_NS       = "${params.PROD_NS}"
    APP           = "bni-revive"   // nama Deployment & Service di k8s
    STAGING_PORT  = "8080"         // sesuaikan dengan port Service kamu
  }

  stages {
    stage('Pull dari GitHub') {
      steps { checkout scm }
    }

    stage('Unit Test') {
      steps { sh './mvnw -B test' }
      post {
        always { junit testResults: 'target/surefire-reports/*.xml' }
      }
    }

    stage('Scan Source & Config') {
      steps {
        sh 'trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL --output trivy-source.txt .'
        sh 'trivy fs --scanners secret --exit-code 1 .'
        sh 'trivy fs --scanners vuln,misconfig --severity CRITICAL --exit-code 1 .'
      }
    }

    stage('Build Image') {
      steps { sh 'docker build -t $IMAGE:$TAG .' }
    }

    stage('Scan Image') {
      steps {
        sh 'trivy image --severity HIGH,CRITICAL --output trivy-image.txt $IMAGE:$TAG'
        sh 'trivy image --severity CRITICAL --exit-code 1 $IMAGE:$TAG'
      }
    }

    stage('Load Image ke Minikube') {
      steps {
        sh '''
          if docker exec minikube systemctl is-active --quiet docker; then
            docker save $IMAGE:$TAG | docker exec -i minikube docker load
          else
            docker save $IMAGE:$TAG | docker exec -i minikube ctr -n k8s.io images import -
          fi
        '''
      }
    }

    stage('Deploy to Staging') {
      steps {
        sh 'kubectl create namespace $STAGING_NS --dry-run=client -o yaml | kubectl apply -f -'
        sh 'kubectl apply -n $STAGING_NS -f k8s/configmap.yaml'
        sh 'sed "s|IMAGE_PLACEHOLDER|$IMAGE:$TAG|" k8s/deployment.yaml | kubectl apply -n $STAGING_NS -f -'
        sh 'kubectl apply -n $STAGING_NS -f k8s/service.yaml'
        sh 'kubectl rollout status deployment/$APP -n $STAGING_NS --timeout=120s'
      }
    }

    stage('Dynamic Scan (OWASP ZAP)') {
          steps {
            sh '''
              set -e

              # 1. Ambil IP Minikube secara dinamis lewat kubectl
              MINIKUBE_IP=$(kubectl get nodes -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}')

              # 2. Fallback dinamis: kalau kosong, ambil langsung dari container Docker minikube
              if [ -z "$MINIKUBE_IP" ]; then
                MINIKUBE_IP=$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' minikube)
              fi

              # 3. Stop pipeline jika tetap tidak dapat IP
              if [ -z "$MINIKUBE_IP" ]; then
                echo "ERROR: Gagal mendapatkan IP Minikube secara dinamis."
                exit 1
              fi

              NODE_PORT=$(kubectl get svc $APP-service -n $STAGING_NS -o jsonpath='{.spec.ports[0].nodePort}')
              TARGET_URL="http://${MINIKUBE_IP}:${NODE_PORT}"

              echo "TARGET_URL = ${TARGET_URL}"

              docker run --rm --network minikube -v "$(pwd):/zap/wrk/:rw" \
                ghcr.io/zaproxy/zaproxy:stable zap-baseline.py \
                -t "${TARGET_URL}" \
                -r zap-report.html || true
            '''
          }
        }

    stage('Change Management Approval') {
      steps {
        input message: 'Cek artifact trivy-source.txt, trivy-image.txt, & zap-report.html. Lanjut deploy ke Production?',
              ok: 'Approve & Deploy Prod'
      }
    }

    stage('Deploy to Production') {
      steps {
        sh 'kubectl create namespace $PROD_NS --dry-run=client -o yaml | kubectl apply -f -'
        sh 'kubectl apply -n $PROD_NS -f k8s/configmap.yaml'
        sh 'sed "s|IMAGE_PLACEHOLDER|$IMAGE:$TAG|" k8s/deployment.yaml | kubectl apply -n $PROD_NS -f -'
        sh 'kubectl apply -n $PROD_NS -f k8s/service.yaml'
      }
    }

    stage('Verify Production') {
      steps { sh 'kubectl rollout status deployment/$APP -n $PROD_NS --timeout=120s' }
      post {
        failure { sh 'kubectl rollout undo deployment/$APP -n $PROD_NS' }
      }
    }
  }

  post {
    always {
      archiveArtifacts artifacts: 'trivy-*.txt,zap-report.html', allowEmptyArchive: true
    }
  }
}