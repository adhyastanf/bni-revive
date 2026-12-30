pipeline {
  agent any

  options {
    disableConcurrentBuilds()
    skipDefaultCheckout()   // pull dilakukan di stage pertama
  }

  parameters {
    string(name: 'IMAGE_TAG', defaultValue: '', trim: true,
           description: 'Tag image. Kosongin = pakai nomor build')
  }

  environment {
    IMAGE     = "bni-revive"
    TAG       = "${params.IMAGE_TAG ?: env.BUILD_NUMBER}"
    NAMESPACE = "default"
    APP       = "bni-revive"       // nama Deployment di k8s
  }

  stages {
    stage('Pull dari GitHub') {
      steps { checkout scm }   // pakai URL, branch, dan credential dari config job
    }

    stage('Unit Test') {
      steps {
        // ganti sesuai bahasa, mis. 'npm ci && npm test' atau 'go test ./...'
        sh 'echo "BELUM ADA TEST - isi command test di sini"'
      }
    }

    stage('Scan Source') {
      steps {
        // laporan lengkap
        sh 'trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL --output trivy-source.txt .'
        // gate: gagal kalau ada secret atau temuan CRITICAL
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

    stage('Deploy to Kubernetes') {
      steps {
        // masukin image ke node minikube (runtime docker maupun containerd)
        sh '''
          if docker exec minikube systemctl is-active --quiet docker; then
            docker save $IMAGE:$TAG | docker exec -i minikube docker load
          else
            docker save $IMAGE:$TAG | docker exec -i minikube ctr -n k8s.io images import -
          fi
        '''
        // Di k8s/deployment.yaml tulis:    image: IMAGE_PLACEHOLDER
        sh 'kubectl apply -n $NAMESPACE -f k8s/configmap.yaml'
        sh 'sed "s|IMAGE_PLACEHOLDER|$IMAGE:$TAG|" k8s/deployment.yaml | kubectl apply -n $NAMESPACE -f -'
        sh 'kubectl apply -n $NAMESPACE -f k8s/service.yaml'
      }
    }

    stage('Verify') {
      steps { sh 'kubectl rollout status deployment/$APP -n $NAMESPACE --timeout=120s' }
      post {
        failure { sh 'kubectl rollout undo deployment/$APP -n $NAMESPACE' }
      }
    }
  }

  post {
    always { archiveArtifacts artifacts: 'trivy-*.txt', allowEmptyArchive: true }
  }
}