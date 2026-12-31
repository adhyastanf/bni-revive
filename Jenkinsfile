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


stage('DAST - OWASP ZAP') {
    steps {
        sh '''
            set -eu

            ZAP_REPORT_DIR="${WORKSPACE}/zap-reports"

            echo "=== Prepare ZAP Report Directory ==="

            rm -rf "${ZAP_REPORT_DIR}"
            install -d -m 0770 "${ZAP_REPORT_DIR}"

            echo "=== Verify Report Directory ==="

            docker run --rm \
                --user "$(id -u):$(id -g)" \
                --mount type=volume,src=jenkins_home,dst=/zap/wrk,volume-subpath=workspace/bni-revive/zap-reports \
                --entrypoint sh \
                ghcr.io/zaproxy/zaproxy:stable \
                -c '
                    set -eu
                    id
                    ls -ldn /zap/wrk
                    touch /zap/wrk/permission-test
                    rm /zap/wrk/permission-test
                    echo "ZAP REPORT DIRECTORY WRITABLE"
                '

            echo "=== Get Staging Target ==="

            MINIKUBE_IP=$(kubectl get nodes \
                -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}')

            NODE_PORT=$(kubectl get svc "${APP}-service" \
                -n "${STAGING_NS}" \
                -o jsonpath='{.spec.ports[0].nodePort}')

            TARGET_URL="http://${MINIKUBE_IP}:${NODE_PORT}"

            echo "Target: ${TARGET_URL}"

            echo "=== Run OWASP ZAP Baseline Scan ==="

            docker run --rm \
                --network minikube \
                --user "$(id -u):$(id -g)" \
                --mount type=volume,src=jenkins_home,dst=/zap/wrk,volume-subpath=workspace/bni-revive/zap-reports \
                --env HOME=/tmp \
                ghcr.io/zaproxy/zaproxy:stable \
                zap-baseline.py \
                    -t "${TARGET_URL}" \
                    -m 3 \
                    -T 10 \
                    -I \
                    -r zap-report.html \
                    -J zap-report.json

            echo "=== ZAP Scan Completed ==="
        '''
    }

    post {
        always {
            archiveArtifacts(
                artifacts: 'zap-reports/**',
                allowEmptyArchive: true,
                fingerprint: true
            )
        }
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
      archiveArtifacts(
        artifacts: 'trivy-*.txt,zap-reports/*.html',
        allowEmptyArchive: true,
        fingerprint: true
      )
    }
  }
}