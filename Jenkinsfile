pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        skipDefaultCheckout()
        timestamps()
        buildDiscarder(
            logRotator(
                numToKeepStr: '20',
                artifactNumToKeepStr: '20'
            )
        )
    }

    parameters {
        choice(
            name: 'STAGING_NS',
            choices: ['staging', 'dev', 'qa'],
            description: 'Pilih namespace Kubernetes untuk Staging'
        )
    }

    environment {
        IMAGE = 'bni-revive'
        APP = 'bni-revive'

        STAGING_NS = "${params.STAGING_NS}"
        PROD_NS = 'production'

        JENKINS_VOLUME = 'jenkins_home'
        ZAP_VOLUME_SUBPATH = 'workspace/bni-revive'
    }

    stages {

        // ==========================================
        // 1. CHECKOUT SOURCE CODE
        // ==========================================

        stage('Checkout Source Code') {
            steps {
                checkout scm

                script {
                    def commitSha = sh(
                        script: 'git rev-parse --short=12 HEAD',
                        returnStdout: true
                    ).trim()

                    if (!commitSha) {
                        error('Failed to retrieve Git commit SHA')
                    }

                    def imageTag = "${commitSha}-${env.BUILD_NUMBER}"

                    env.GIT_SHA = commitSha
                    env.TAG = imageTag

                    echo "Git SHA   : ${env.GIT_SHA}"
                    echo "Image Tag : ${env.TAG}"
                }
            }
        }

        // ==========================================
        // 2. VALIDATE ENVIRONMENT
        // ==========================================

        stage('Validate Environment') {
            steps {
                sh '''
                    set -eu

                    echo "=== Validate Kubernetes Context ==="

                    kubectl config current-context
                    kubectl get nodes

                    echo "=== Validate Namespace ==="

                    if [ "$STAGING_NS" = "$PROD_NS" ]; then
                        echo "ERROR: Staging and Production namespace cannot be the same."
                        exit 1
                    fi

                    echo "Staging Namespace    : $STAGING_NS"
                    echo "Production Namespace : $PROD_NS"
                '''
            }
        }

        // ==========================================
        // 3. UNIT TEST
        // ==========================================

        stage('Unit Test') {
            steps {
                sh './mvnw -B test'
            }

            post {
                always {
                    junit(
                        testResults: 'target/surefire-reports/*.xml',
                        allowEmptyResults: false
                    )
                }
            }
        }

        // ==========================================
        // 4. SONARQUBE ANALYSIS (SAST & CODE QUALITY)
        // ==========================================

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                            -Dsonar.projectKey="$APP" \
                            -Dsonar.projectName="$APP"
                    '''
                }
            }
        }

        // ==========================================
        // 5. SONARQUBE QUALITY GATE
        // ==========================================

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        // ==========================================
        // 6. TRIVY SOURCE & SECRET SCAN
        // ==========================================

        stage('Scan Source & Config') {
            steps {
                sh '''
                    set +e

                    echo "=== Trivy Source & Misconfiguration Scan ==="

                    trivy fs \
                        --scanners vuln,misconfig \
                        --severity HIGH,CRITICAL \
                        --exit-code 1 \
                        --format table \
                        --output trivy-source.txt \
                        .

                    SOURCE_STATUS=$?

                    echo "=== Source Findings ==="

                    if [ -f trivy-source.txt ]; then
                        cat trivy-source.txt
                    fi

                    echo "=== Trivy Secret Scan ==="

                    trivy fs \
                        --scanners secret \
                        --exit-code 1 \
                        --format table \
                        --output trivy-secrets.txt \
                        .

                    SECRET_STATUS=$?

                    echo "=== Secret Findings ==="

                    if [ -f trivy-secrets.txt ]; then
                        cat trivy-secrets.txt
                    fi

                    echo "=== Security Scan Summary ==="

                    echo "Source Scan Exit Code: $SOURCE_STATUS"
                    echo "Secret Scan Exit Code: $SECRET_STATUS"

                    if [ "$SOURCE_STATUS" -ne 0 ] || [ "$SECRET_STATUS" -ne 0 ]; then
                        echo "SECURITY GATE FAILED"
                        exit 1
                    fi

                    echo "SECURITY GATE PASSED"
                '''
            }

            post {
                always {
                    archiveArtifacts(
                        artifacts: 'trivy-source.txt,trivy-secrets.txt',
                        allowEmptyArchive: true,
                        fingerprint: true
                    )
                }
            }
        }

        // ==========================================
        // 7. BUILD DOCKER IMAGE
        // ==========================================

        stage('Build Docker Image') {
            steps {
                sh '''
                    set -eu

                    : "${GIT_SHA:?GIT_SHA is empty}"
                    : "${TAG:?TAG is empty}"

                    echo "=== Build Docker Image ==="
                    echo "Image: $IMAGE:$TAG"

                    docker build \
                        --pull \
                        --label "org.opencontainers.image.revision=$GIT_SHA" \
                        --label "org.opencontainers.image.version=$TAG" \
                        -t "$IMAGE:$TAG" \
                        .
                '''
            }
        }

        // ==========================================
        // 8. SCAN DOCKER IMAGE
        // ==========================================

        stage('Scan Docker Image') {
            steps {
                sh '''
                    set -eu

                    echo "=== Trivy Image Scan ==="

                    trivy image \
                        --severity HIGH,CRITICAL \
                        --exit-code 1 \
                        --format table \
                        --output trivy-image.txt \
                        "$IMAGE:$TAG"

                    echo "Image security scan PASSED."
                '''
            }

            post {
                always {
                    archiveArtifacts(
                        artifacts: 'trivy-image.txt',
                        allowEmptyArchive: true,
                        fingerprint: true
                    )
                }
            }
        }

        // ==========================================
        // 9. LOAD IMAGE TO MINIKUBE
        // ==========================================

        stage('Load Image ke Minikube') {
            steps {
                sh '''
                    set -eu

                    echo "=== Load Image into Minikube ==="

                    docker image inspect "$IMAGE:$TAG" > /dev/null

                    if docker exec minikube systemctl is-active --quiet docker; then

                        docker save "$IMAGE:$TAG" | \
                            docker exec -i minikube docker load

                    else

                        docker save "$IMAGE:$TAG" | \
                            docker exec -i minikube ctr \
                                -n k8s.io images import -

                    fi

                    echo "Image loaded: $IMAGE:$TAG"
                '''
            }
        }

        // ==========================================
        // 10. DEPLOY TO STAGING
        // ==========================================

        stage('Deploy to Staging') {
            steps {
                sh '''
                    set -eu

                    echo "=== Prepare Staging Namespace ==="

                    kubectl create namespace "$STAGING_NS" \
                        --dry-run=client -o yaml | \
                        kubectl apply -f -

                    echo "=== Apply ConfigMap ==="

                    kubectl apply \
                        -n "$STAGING_NS" \
                        -f k8s/configmap.yaml

                    echo "=== Apply Deployment ==="

                    sed "s|IMAGE_PLACEHOLDER|$IMAGE:$TAG|g" \
                        k8s/deployment.yaml | \
                        kubectl apply -n "$STAGING_NS" -f -

                    echo "=== Apply Service ==="

                    kubectl apply \
                        -n "$STAGING_NS" \
                        -f k8s/service.yaml

                    echo "=== Verify Staging Rollout ==="

                    kubectl rollout status \
                        deployment/"$APP" \
                        -n "$STAGING_NS" \
                        --timeout=180s

                    echo "=== Verify Service Endpoints ==="

                    ENDPOINTS=$(kubectl get endpoints "$APP-service" \
                        -n "$STAGING_NS" \
                        -o jsonpath='{.subsets[*].addresses[*].ip}')

                    if [ -z "$ENDPOINTS" ]; then
                        echo "ERROR: Staging service has no ready endpoints."
                        exit 1
                    fi

                    echo "Staging endpoints: $ENDPOINTS"

                    kubectl get pods -n "$STAGING_NS"
                    kubectl get svc -n "$STAGING_NS"
                '''
            }
        }

        // ==========================================
        // 11. DAST - OWASP ZAP API SCAN
        // ==========================================

        stage('DAST - OWASP ZAP API Scan') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'bni-revive-api-login',
                        usernameVariable: 'API_USER',
                        passwordVariable: 'API_PASS'
                    )
                ]) {
                    sh '''
                        set -eu

                        echo "=== Prepare ZAP Reports ==="
                        rm -f "$WORKSPACE/zap-report.html" "$WORKSPACE/zap-report.json"

                        echo "=== Get Staging Target ==="
                        MINIKUBE_IP=$(kubectl get nodes \
                            -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}')

                        NODE_PORT=$(kubectl get svc "$APP-service" \
                            -n "$STAGING_NS" \
                            -o jsonpath='{.spec.ports[0].nodePort}')

                        TARGET_URL="http://${MINIKUBE_IP}:${NODE_PORT}"
                        OPENAPI_URL="${TARGET_URL}/v3/api-docs"
                        LOGIN_URL="${TARGET_URL}/api/auth/login"

                        echo "Target  : $TARGET_URL"
                        echo "OpenAPI : $OPENAPI_URL"

                        echo "=== Fetch Fresh JWT Token ==="
                        set +x
                        LOGIN_RESP=$(docker run --rm --network minikube curlimages/curl:latest \
                            -fsS -X POST "$LOGIN_URL" \
                            -H "Content-Type: application/json" \
                            -d "{\\"username\\":\\"${API_USER}\\",\\"password\\":\\"${API_PASS}\\"}")

                        BEARER_TOKEN=$(echo "$LOGIN_RESP" | sed -n 's/.*"accessToken":"\\([^"]*\\)".*/\\1/p')

                        if [ -z "$BEARER_TOKEN" ]; then
                            set -x
                            echo "ERROR: Gagal mengambil Bearer token dari $LOGIN_URL"
                            exit 1
                        fi

                        echo "=== Test Auth ke Protected Endpoint ==="
                        docker run --rm --network minikube curlimages/curl:latest \
                            -fsS -o /dev/null -w "HTTP Status /api/watchlist: %{http_code}\\n" \
                            -H "Authorization: Bearer ${BEARER_TOKEN}" \
                            "${TARGET_URL}/api/watchlist?page=0&size=20"

                        echo "=== Run OWASP ZAP API Scan ==="
                        docker run --rm \
                            --network minikube \
                            --user "$(id -u):$(id -g)" \
                            --mount type=volume,src="$JENKINS_VOLUME",dst=/zap/wrk,volume-subpath="$ZAP_VOLUME_SUBPATH" \
                            --env HOME=/tmp \
                            --env ZAP_AUTH_HEADER="Authorization" \
                            --env ZAP_AUTH_HEADER_VALUE="Bearer ${BEARER_TOKEN}" \
                            --env ZAP_AUTH_HEADER_SITE="${MINIKUBE_IP}" \
                            ghcr.io/zaproxy/zaproxy:stable \
                            zap-api-scan.py \
                                -t "$OPENAPI_URL" \
                                -f openapi \
                                -T 10 \
                                -I \
                                -r zap-report.html \
                                -J zap-report.json
                        set -x

                        echo "=== Verify ZAP Reports ==="
                        test -s "$WORKSPACE/zap-report.html"
                        test -s "$WORKSPACE/zap-report.json"
                        ls -lh "$WORKSPACE"/zap-report.*
                    '''
                }
            }

            post {
                always {
                    archiveArtifacts(
                        artifacts: 'zap-report.html,zap-report.json',
                        allowEmptyArchive: true,
                        fingerprint: true
                    )
                }
            }
        }

        // ==========================================
        // 12. CHANGE MANAGEMENT APPROVAL
        // ==========================================

        stage('Change Management Approval') {
            steps {
                script {
                    timeout(time: 30, unit: 'MINUTES') {
                        def approval = input(
                            id: 'ProdApproval',
                            message: """
Review Jenkins build artifacts & SonarQube Dashboard:
- trivy-source.txt
- trivy-secrets.txt
- trivy-image.txt
- zap-report.html
- zap-report.json

Pilih tindakan untuk tahap selanjutnya:
                            """.trim(),
                            ok: 'Konfirmasi Pilihan',
                            parameters: [
                                choice(
                                    name: 'DEPLOY_ACTION',
                                    choices: [
                                        'SKIP_PROD - Selesai di Staging saja',
                                        'DEPLOY_PROD - Lanjut Deploy ke Production'
                                    ],
                                    description: 'Pilih apakah ingin melanjutkan deployment ke Production atau berhenti di Staging'
                                ),
                                booleanParam(
                                    name: 'CONFIRM_CHECKLIST',
                                    defaultValue: false,
                                    description: 'Checklist: Saya sudah mereview semua hasil scan (SonarQube, Trivy & OWASP ZAP) dan menyetujui aksi di atas'
                                )
                            ]
                        )

                        env.DEPLOY_ACTION = approval.DEPLOY_ACTION
                        env.CONFIRM_CHECKLIST = approval.CONFIRM_CHECKLIST.toString()

                        if (env.DEPLOY_ACTION.startsWith('DEPLOY_PROD') && !approval.CONFIRM_CHECKLIST) {
                            error('Checklist konfirmasi wajib dicentang sebelum melanjutkan deploy ke Production!')
                        }

                        echo "Approval Decision : ${env.DEPLOY_ACTION}"
                        echo "Checklist Checked : ${env.CONFIRM_CHECKLIST}"
                    }
                }
            }
        }

        // ==========================================
        // 13. DEPLOY & VERIFY PRODUCTION
        // ==========================================

        stage('Deploy & Verify Production') {
            when {
                expression {
                    return env.DEPLOY_ACTION?.startsWith('DEPLOY_PROD')
                }
            }
            steps {
                script {

                    // Simpan status deployment sebelumnya.
                    def prodDeploymentExisted = (
                        sh(
                            script: '''
                                kubectl get deployment "$APP" \
                                    -n "$PROD_NS" >/dev/null 2>&1
                            ''',
                            returnStatus: true
                        ) == 0
                    )

                    // Simpan revision sebelumnya untuk rollback.
                    def previousRevision = ''

                    if (prodDeploymentExisted) {
                        previousRevision = sh(
                            script: '''
                                kubectl get deployment "$APP" \
                                    -n "$PROD_NS" \
                                    -o jsonpath='{.metadata.annotations.deployment\\.kubernetes\\.io/revision}'
                            ''',
                            returnStdout: true
                        ).trim()

                        echo "Previous Production Revision: ${previousRevision}"
                    }

                    try {

                        sh '''
                            set -eu

                            echo "=== Prepare Production Namespace ==="

                            kubectl create namespace "$PROD_NS" \
                                --dry-run=client -o yaml | \
                                kubectl apply -f -

                            echo "=== Apply ConfigMap ==="

                            kubectl apply \
                                -n "$PROD_NS" \
                                -f k8s/configmap.yaml

                            echo "=== Deploy Production ==="

                            sed "s|IMAGE_PLACEHOLDER|$IMAGE:$TAG|g" \
                                k8s/deployment.yaml | \
                                kubectl apply -n "$PROD_NS" -f -

                            kubectl apply \
                                -n "$PROD_NS" \
                                -f k8s/service.yaml

                            echo "=== Verify Production Rollout ==="

                            kubectl rollout status \
                                deployment/"$APP" \
                                -n "$PROD_NS" \
                                --timeout=180s

                            echo "=== Verify Production Endpoints ==="

                            ENDPOINTS=$(kubectl get endpoints "$APP-service" \
                                -n "$PROD_NS" \
                                -o jsonpath='{.subsets[*].addresses[*].ip}')

                            if [ -z "$ENDPOINTS" ]; then
                                echo "ERROR: Production service has no ready endpoints."
                                exit 1
                            fi

                            echo "Production endpoints: $ENDPOINTS"

                            kubectl get pods -n "$PROD_NS"
                            kubectl get svc -n "$PROD_NS"
                        '''

                    } catch (err) {

                        echo "Production deployment or verification failed."

                        if (prodDeploymentExisted && previousRevision) {

                            echo "Rolling back to revision ${previousRevision}"

                            sh """
                                kubectl rollout undo deployment/"$APP" \
                                    -n "$PROD_NS" \
                                    --to-revision=${previousRevision}

                                kubectl rollout status deployment/"$APP" \
                                    -n "$PROD_NS" \
                                    --timeout=180s
                            """

                        } else {

                            echo "No previous deployment exists. Removing failed initial deployment."

                            sh '''
                                kubectl delete deployment "$APP" \
                                    -n "$PROD_NS" \
                                    --ignore-not-found=true
                            '''
                        }

                        throw err
                    }
                }
            }
        }
    }

    // ==========================================
    // PIPELINE POST ACTIONS
    // ==========================================

    post {
        always {
            echo '=== Pipeline Finished ==='

            echo "Image: ${env.IMAGE}:${env.TAG}"
            echo "Git SHA: ${env.GIT_SHA}"
            echo "Staging Namespace: ${env.STAGING_NS}"
            echo "Production Namespace: ${env.PROD_NS}"
            echo "Deploy Action: ${env.DEPLOY_ACTION ?: 'N/A'}"
        }

        success {
            echo 'Pipeline completed successfully.'
        }

        failure {
            echo 'Pipeline failed. Review Jenkins console output and archived reports.'
        }

        aborted {
            echo 'Pipeline was aborted.'
        }
    }
}