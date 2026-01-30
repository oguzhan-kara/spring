/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         JENKINSFILE (CI/CD PIPELINE)                          ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ Jenkins ile Continuous Integration/Continuous Deployment pipeline.            ║
 * ║ Her commit'te otomatik build, test ve deploy yapar.                          ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 *
 * JENKINS NEDIR?
 * ==============
 * Acik kaynakli CI/CD automation server.
 * Build, test, deploy islemlerini otomatiklestirir.
 *
 * CI/CD NEDIR?
 * ============
 *
 * CI (Continuous Integration):
 * - Her commit'te kod otomatik derlenir
 * - Unit testler calistirilir
 * - Kod kalitesi kontrol edilir
 * - Erken hata tespiti
 *
 * CD (Continuous Deployment/Delivery):
 * - Basarili build sonrasi otomatik deploy
 * - Staging/Production ortamlarina
 * - Zero-downtime deployment
 *
 * NEDEN CI/CD?
 * ============
 *
 * 1. ERKEN HATA TESPITI
 *    - Her commit test edilir
 *    - Bug'lar hemen tespit edilir
 *    - "It works on my machine" problemi yok
 *
 * 2. HIZLI GERI BILDIRIM
 *    - Developer commit eder
 *    - 5-10 dakikada sonuc alir
 *    - Kirmizi/Yesil durum
 *
 * 3. TUTARLI BUILD
 *    - Her zaman ayni ortamda build
 *    - Bagimliliklarin dogru oldugu garanti
 *    - Reproducible builds
 *
 * 4. OTOMATIK DEPLOYMENT
 *    - Manuel hata riski yok
 *    - Hizli release cycle
 *    - Rollback kolayligi
 *
 * JENKINSFILE TIPLERI
 * ===================
 *
 * 1. DECLARATIVE PIPELINE (Bu dosya):
 *    - Daha okunaklı
 *    - Yapilandirilmis syntax
 *    - Baslangic icin ideal
 *
 * 2. SCRIPTED PIPELINE:
 *    - Daha esnek (Groovy)
 *    - Karmasik senaryolar icin
 *    - Daha fazla kontrol
 */

// Declarative Pipeline
pipeline {
    /**
     * AGENT NEDIR?
     * ============
     * Pipeline'in nerede calisacagini belirler.
     *
     * agent any        : Herhangi bir uygun agent
     * agent none       : Agent yok (stage'lerde belirt)
     * agent { label 'linux' } : Belirli label'li agent
     * agent { docker { image 'maven:3.9' } } : Docker container'da
     */
    agent any

    /**
     * TOOLS
     * =====
     * Jenkins'te tanimli tool'lari kullan.
     * Global Tool Configuration'da tanimlanmis olmali.
     */
    tools {
        jdk 'JDK17'       // Jenkins'te tanimli JDK 17
        maven 'Maven3'    // Jenkins'te tanimli Maven 3
    }

    /**
     * ENVIRONMENT VARIABLES
     * =====================
     * Pipeline boyunca kullanilacak degiskenler.
     *
     * credentials(): Jenkins Credentials'tan secret al
     * Bu sayede password'ler kod'da gorunmez!
     */
    environment {
        // Docker registry bilgileri
        DOCKER_REGISTRY = 'docker.io'
        DOCKER_NAMESPACE = 'ingbank'

        // Uygulama versiyonu
        APP_VERSION = '1.0.0'

        // SonarQube (Kod kalite analizi)
        SONAR_HOST = 'http://sonarqube:9000'

        // Slack bildirimleri icin webhook
        // SLACK_WEBHOOK = credentials('slack-webhook')
    }

    /**
     * OPTIONS
     * =======
     * Pipeline genel ayarlari.
     */
    options {
        // Build numarasini kaydet
        buildDiscarder(logRotator(numToKeepStr: '10'))

        // Timeout (30 dakika)
        timeout(time: 30, unit: 'MINUTES')

        // Console'a timestamp ekle
        timestamps()

        // Ayni anda tek build calistir
        disableConcurrentBuilds()
    }

    /**
     * STAGES
     * ======
     * Pipeline adimlari. Her stage bir is birimini temsil eder.
     *
     * Tipik CI/CD adimlari:
     * 1. Checkout      - Kodu cek
     * 2. Build         - Derle
     * 3. Test          - Testleri calistir
     * 4. Code Analysis - Kod kalite analizi
     * 5. Package       - JAR/WAR olustur
     * 6. Docker Build  - Docker image olustur
     * 7. Deploy        - Deploy et
     */
    stages {
        /**
         * STAGE 1: CHECKOUT
         * =================
         * Git repository'den kodu cek.
         */
        stage('Checkout') {
            steps {
                echo '===== KAYNAK KOD CEKILIYOR ====='

                // Git'ten checkout (Jenkinsfile ayni repo'da oldugu icin otomatik)
                checkout scm

                // Branch ve commit bilgisi
                script {
                    env.GIT_BRANCH = sh(script: 'git rev-parse --abbrev-ref HEAD', returnStdout: true).trim()
                    env.GIT_COMMIT_SHORT = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                }

                echo "Branch: ${env.GIT_BRANCH}"
                echo "Commit: ${env.GIT_COMMIT_SHORT}"
            }
        }

        /**
         * STAGE 2: BUILD
         * ==============
         * Maven ile projeyi derle.
         *
         * mvn clean compile:
         * - clean: Onceki build ciktilari sil
         * - compile: Java dosyalarini derle
         *
         * -DskipTests: Testleri atla (sonraki stage'de calisacak)
         */
        stage('Build') {
            steps {
                echo '===== PROJE DERLENIYOR ====='

                // Her servis icin paralel build
                dir('backend') {
                    sh '''
                        echo "Account Service derleniyor..."
                        cd account-service && mvn clean compile -DskipTests

                        echo "Transaction Service derleniyor..."
                        cd ../transaction-service && mvn clean compile -DskipTests

                        echo "Notification Service derleniyor..."
                        cd ../notification-service && mvn clean compile -DskipTests

                        echo "Analytics Service derleniyor..."
                        cd ../analytics-service && mvn clean compile -DskipTests

                        echo "Discovery Service derleniyor..."
                        cd ../discovery-service && mvn clean compile -DskipTests

                        echo "API Gateway derleniyor..."
                        cd ../api-gateway && mvn clean compile -DskipTests
                    '''
                }
            }
        }

        /**
         * STAGE 3: UNIT TESTS
         * ===================
         * Unit testleri calistir ve sonuclari raporla.
         *
         * NEDEN AYRI STAGE?
         * - Test failure build failure'dan ayri
         * - Test raporlari ayri gorulebilir
         * - Paralel test calistirma imkani
         */
        stage('Unit Tests') {
            steps {
                echo '===== UNIT TESTLER CALISTIRILIYOR ====='

                dir('backend') {
                    sh '''
                        echo "Account Service testleri..."
                        cd account-service && mvn test

                        echo "Transaction Service testleri..."
                        cd ../transaction-service && mvn test
                    '''
                }
            }

            /**
             * POST ACTIONS
             * ============
             * Stage sonrasi yapilacak islemler.
             *
             * always: Her zaman calistir
             * success: Sadece basariliysa
             * failure: Sadece basarisizsa
             */
            post {
                always {
                    // JUnit test sonuclarini raporla
                    junit '**/target/surefire-reports/*.xml'

                    // Test coverage raporu (JaCoCo)
                    // jacoco(execPattern: '**/target/jacoco.exec')
                }
            }
        }

        /**
         * STAGE 4: CODE QUALITY ANALYSIS (SONARQUBE)
         * ==========================================
         * Statik kod analizi yapar.
         *
         * SONARQUBE NEDIR?
         * ================
         * Kod kalite analiz platformu.
         *
         * Kontrol ettikleri:
         * - Code smells (kotu pratikler)
         * - Bugs (potansiyel hatalar)
         * - Security vulnerabilities
         * - Test coverage
         * - Code duplication
         *
         * QUALITY GATE:
         * Belirli kriterleri gecemeyen kod deploy edilmez!
         * - Coverage > %80
         * - No critical bugs
         * - No security vulnerabilities
         */
        stage('Code Analysis') {
            // Sadece main/develop branch'lerinde calistir
            when {
                anyOf {
                    branch 'main'
                    branch 'develop'
                }
            }
            steps {
                echo '===== KOD KALITE ANALIZI ====='

                // SonarQube analizi (opsiyonel - SonarQube kuruluysa)
                // withSonarQubeEnv('SonarQube') {
                //     dir('backend/account-service') {
                //         sh 'mvn sonar:sonar'
                //     }
                // }

                echo 'SonarQube analizi atlanıyor (kurulum gerekli)'
            }
        }

        /**
         * STAGE 5: PACKAGE
         * ================
         * JAR dosyalari olustur.
         *
         * mvn package:
         * - Compile + Test + JAR olusturma
         * - target/ klasorunde JAR dosyasi
         *
         * -DskipTests: Testler zaten yukarida calistirildi
         */
        stage('Package') {
            steps {
                echo '===== JAR DOSYALARI OLUSTURULUYOR ====='

                dir('backend') {
                    sh '''
                        cd account-service && mvn package -DskipTests
                        cd ../transaction-service && mvn package -DskipTests
                        cd ../notification-service && mvn package -DskipTests
                        cd ../analytics-service && mvn package -DskipTests
                        cd ../discovery-service && mvn package -DskipTests
                        cd ../api-gateway && mvn package -DskipTests
                    '''
                }
            }

            post {
                success {
                    // JAR dosyalarini artifact olarak sakla
                    archiveArtifacts artifacts: '**/target/*.jar', fingerprint: true
                }
            }
        }

        /**
         * STAGE 6: DOCKER BUILD
         * =====================
         * Docker image'larini olustur.
         *
         * DOCKER IMAGE NEDIR?
         * ===================
         * Uygulamanin container olarak calisabilecegi paket.
         *
         * Build, ship, run:
         * - Build: JAR + Dockerfile = Image
         * - Ship: Image'i registry'ye push et
         * - Run: Container olarak calistir
         */
        stage('Docker Build') {
            when {
                anyOf {
                    branch 'main'
                    branch 'develop'
                }
            }
            steps {
                echo '===== DOCKER IMAGE OLUSTURULUYOR ====='

                script {
                    // Her servis icin Docker image olustur
                    def services = ['account-service', 'transaction-service',
                                    'notification-service', 'analytics-service',
                                    'discovery-service', 'api-gateway']

                    services.each { service ->
                        echo "Building ${service}..."

                        dir("backend/${service}") {
                            // Docker image build
                            // docker.build("${DOCKER_NAMESPACE}/${service}:${APP_VERSION}-${GIT_COMMIT_SHORT}")
                            echo "docker build -t ${DOCKER_NAMESPACE}/${service}:${APP_VERSION}-${GIT_COMMIT_SHORT} ."
                        }
                    }
                }
            }
        }

        /**
         * STAGE 7: DOCKER PUSH
         * ====================
         * Docker image'larini registry'ye push et.
         *
         * DOCKER REGISTRY NEDIR?
         * ======================
         * Docker image'larinin depolandigi yer.
         *
         * Ornekler:
         * - Docker Hub (docker.io)
         * - Amazon ECR
         * - Google Container Registry
         * - Azure Container Registry
         * - Harbor (self-hosted)
         */
        stage('Docker Push') {
            when {
                branch 'main'
            }
            steps {
                echo '===== DOCKER IMAGES PUSH EDILIYOR ====='

                // Docker registry'ye login
                // withCredentials([usernamePassword(
                //     credentialsId: 'docker-credentials',
                //     usernameVariable: 'DOCKER_USER',
                //     passwordVariable: 'DOCKER_PASS'
                // )]) {
                //     sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                //
                //     // Her image'i push et
                //     sh "docker push ${DOCKER_NAMESPACE}/account-service:${APP_VERSION}"
                // }

                echo 'Docker push atlanıyor (registry kimlik bilgileri gerekli)'
            }
        }

        /**
         * STAGE 8: DEPLOY TO STAGING
         * ==========================
         * Staging ortamina deploy et.
         *
         * STAGING NEDIR?
         * ==============
         * Production'a benzer test ortami.
         *
         * Amaci:
         * - Production-like ortamda test
         * - QA testi
         * - Performance testi
         * - UAT (User Acceptance Testing)
         */
        stage('Deploy to Staging') {
            when {
                branch 'develop'
            }
            steps {
                echo '===== STAGING ORTAMINA DEPLOY ====='

                // Kubernetes deploy (kubectl veya Helm)
                // sh 'kubectl apply -f k8s/staging/ -n staging'

                // Docker Compose ile
                // sh 'docker-compose -f docker-compose.staging.yml up -d'

                echo 'Staging deploy atlanıyor (Kubernetes/Docker Compose kurulumu gerekli)'
            }
        }

        /**
         * STAGE 9: DEPLOY TO PRODUCTION
         * =============================
         * Production ortamina deploy et.
         *
         * INPUT: Manuel onay gerektirir!
         * Otomatik production deploy tehlikeli olabilir.
         */
        stage('Deploy to Production') {
            when {
                branch 'main'
            }
            steps {
                echo '===== PRODUCTION DEPLOY ====='

                // Manuel onay iste
                input message: 'Production ortamina deploy edilsin mi?',
                      ok: 'Deploy Et',
                      submitter: 'admin,devops'

                echo 'Production deploy onaylandi!'

                // Kubernetes deploy
                // sh 'kubectl apply -f k8s/production/ -n production'

                echo 'Production deploy atlanıyor (Kubernetes kurulumu gerekli)'
            }
        }
    }

    /**
     * POST ACTIONS (PIPELINE LEVEL)
     * =============================
     * Tum pipeline sonrasi yapilacak islemler.
     */
    post {
        success {
            echo '===== PIPELINE BASARIYLA TAMAMLANDI ====='

            // Slack bildirimi
            // slackSend(
            //     channel: '#builds',
            //     color: 'good',
            //     message: "Build SUCCESS: ${env.JOB_NAME} #${env.BUILD_NUMBER}"
            // )
        }

        failure {
            echo '===== PIPELINE BASARISIZ ====='

            // Slack bildirimi
            // slackSend(
            //     channel: '#builds',
            //     color: 'danger',
            //     message: "Build FAILED: ${env.JOB_NAME} #${env.BUILD_NUMBER}"
            // )

            // Email bildirimi
            // emailext(
            //     subject: "Build Failed: ${env.JOB_NAME}",
            //     body: "Check console output at ${env.BUILD_URL}",
            //     to: 'dev-team@company.com'
            // )
        }

        always {
            // Workspace temizligi (disk alani korumak icin)
            cleanWs()
        }
    }
}

/**
 * ╔══════════════════════════════════════════════════════════════════════════════╗
 * ║                         JENKINS BEST PRACTICES                               ║
 * ╠══════════════════════════════════════════════════════════════════════════════╣
 * ║ 1. Declarative pipeline kullan (daha okunaklı)                               ║
 * ║ 2. Parallel stages kullan (hizlandirmak icin)                                ║
 * ║ 3. Credentials'i Jenkins'te sakla (kod'da olmasin)                           ║
 * ║ 4. Test sonuclarini raporla (JUnit, JaCoCo)                                  ║
 * ║ 5. Production deploy'da manuel onay iste                                      ║
 * ║ 6. Bildirimleri yapilandir (Slack, Email)                                    ║
 * ║ 7. Artifact'leri sakla (JAR, Docker image)                                   ║
 * ║ 8. Workspace'i temizle (disk dolmasin)                                       ║
 * ╚══════════════════════════════════════════════════════════════════════════════╝
 */
