pipeline {
    agent any

    tools {
        gradle 'gradle'
    }

    environment {
        REGISTRY     = 'smart-balance'
        KIND_CLUSTER = 'smart-balance'
        SONAR_TOKEN  = credentials('11')
        JAVA_HOME    = '/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home'
        PATH         = "${JAVA_HOME}/bin:/opt/homebrew/bin:/usr/local/bin:${PATH}"
    }

    stages {

        stage('Setup') {
            steps {
                sh 'echo "testcontainers.reuse.enable=true" > ~/.testcontainers.properties'
            }
        }

        stage('Detect Changes') {
            steps {
                script {
                    def changes = sh(script: 'git diff --name-only origin/master...HEAD || echo "all"', returnStdout: true).trim()
                    env.BUILD_AUTH            = changes.contains('auth-service')            || changes == 'all' ? 'true' : 'false'
                    env.BUILD_CLIENT_DATA     = changes.contains('client-data-service')     || changes == 'all' ? 'true' : 'false'
                    env.BUILD_SCENARIO_ENGINE = changes.contains('scenario-engine')         || changes == 'all' ? 'true' : 'false'
                    env.BUILD_AI_AGENT        = changes.contains('ai-agent-service')        || changes == 'all' ? 'true' : 'false'
                    env.BUILD_NOTIFICATION    = changes.contains('notification-svc')    || changes == 'all' ? 'true' : 'false'
                    env.BUILD_API_GATEWAY     = changes.contains('api-gateway')             || changes == 'all' ? 'true' : 'false'
                    env.BUILD_ANALYTICS_SVC   = changes.contains('analytics-service')       || changes == 'all' ? 'true' : 'false'
                    env.BUILD_ANALYTICS_UI    = changes.contains('analytics-ui')            || changes == 'all' ? 'true' : 'false'
                    env.BUILD_DATA_GEN        = changes.contains('data-generator')          || changes == 'all' ? 'true' : 'false'
                }
            }
        }

        stage('Spotless Check') {
            steps {
                script {
                    def services = [
                        [env.BUILD_AUTH,            'auth-service'],
                        [env.BUILD_SCENARIO_ENGINE, 'scenario-engine'],
                        [env.BUILD_DATA_GEN,        'data-generator'],
                    ]
                    services.each { item ->
                        if (item[0] == 'true') {
                            def svc = item[1]
                            dir(svc) {
                                sh 'gradle spotlessCheck'
                            }
                        }
                    }
                }
            }
        }

        stage('Build & Test Java/Kotlin') {
            parallel {
                stage('auth-service') {
                    when { expression { env.BUILD_AUTH == 'true' } }
                    steps {
                        dir('auth-service') {
                            sh 'gradle clean build'
                        }
                    }
                }
                stage('client-data-service') {
                    when { expression { env.BUILD_CLIENT_DATA == 'true' } }
                    steps {
                        dir('client-data-service') {
                            sh 'gradle clean build'
                        }
                    }
                }
                stage('scenario-engine') {
                    when { expression { env.BUILD_SCENARIO_ENGINE == 'true' } }
                    steps {
                        dir('scenario-engine') {
                            sh 'gradle clean build'
                        }
                    }
                }
                stage('analytics-service') {
                    when { expression { env.BUILD_ANALYTICS_SVC == 'true' } }
                    steps {
                        dir('analytics-service') {
                            sh 'gradle clean build'
                        }
                    }
                }
                stage('data-generator') {
                    when { expression { env.BUILD_DATA_GEN == 'true' } }
                    steps {
                        dir('data-generator') {
                            sh 'gradle clean build'
                        }
                    }
                }
            }
        }

        stage('Build & Test Go') {
            parallel {
                stage('ai-agent-service') {
                    when { expression { env.BUILD_AI_AGENT == 'true' } }
                    steps {
                        dir('ai-agent-service') {
                            sh 'go test ./...'
                            sh 'go build -o bin/ai-agent-service ./cmd'
                        }
                    }
                }
                stage('notification-svc') {
                    when { expression { env.BUILD_NOTIFICATION == 'true' } }
                    steps {
                        dir('notification-svc') {
                            sh 'go test ./...'
                            sh 'go build -o bin/notification-svc ./cmd'
                        }
                    }
                }
                stage('api-gateway') {
                    when { expression { env.BUILD_API_GATEWAY == 'true' } }
                    steps {
                        dir('api-gateway') {
                            sh 'go test ./...'
                            sh 'go build -o bin/api-gateway ./cmd'
                        }
                    }
                }
            }
        }

        stage('Build & Test Frontend') {
            when { expression { env.BUILD_ANALYTICS_UI == 'true' } }
            steps {
                dir('analytics-ui') {
                    sh 'npm ci'
                    sh 'npm run lint'
                    sh 'npm run test:coverage'
                    sh 'npm run build'
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('Local SonarQube') {
                    script {
                        def scannerHome = tool 'SonarScanner'
                        def javaServices = [
                            [env.BUILD_AUTH,            'auth-service'],
                            [env.BUILD_CLIENT_DATA,     'client-data-service'],
                            [env.BUILD_SCENARIO_ENGINE, 'scenario-engine'],
                            [env.BUILD_ANALYTICS_SVC,   'analytics-service'],
                            [env.BUILD_DATA_GEN,        'data-generator'],
                        ]
                        javaServices.each { item ->
                            if (item[0] == 'true') {
                                def svc = item[1]
                                dir(svc) {
                                    def srcDir = fileExists('src/main/kotlin') ? 'src/main/kotlin' : 'src/main/java'
                                    def testDir = fileExists('src/test/kotlin') ? 'src/test/kotlin' : 'src/test/java'
                                    sh """${scannerHome}/bin/sonar-scanner \
                                        -Dsonar.projectKey=smart-balance-${svc} \
                                        -Dsonar.projectName='Smart Balance - ${svc}' \
                                        -Dsonar.sources=${srcDir} \
                                        -Dsonar.tests=${testDir} \
                                        -Dsonar.java.binaries=build/classes \
                                        -Dsonar.coverage.jacoco.xmlReportPaths=build/reports/jacoco/test/jacocoTestReport.xml \
                                        -Dsonar.sourceEncoding=UTF-8"""
                                }
                            }
                        }
                    }
                }
            }
        }

        stage('SonarQube Quality Gate') {
            steps {
                script {
                    def token = 'squ_66b79ebb0912c965f3d3d1cc505aec04bc765c0d'
                    def projects = []
                    if (env.BUILD_AUTH == 'true') projects.add('smart-balance-auth-service')
                    if (env.BUILD_CLIENT_DATA == 'true') projects.add('smart-balance-client-data-service')
                    if (env.BUILD_SCENARIO_ENGINE == 'true') projects.add('smart-balance-scenario-engine')
                    if (env.BUILD_DATA_GEN == 'true') projects.add('smart-balance-data-generator')

                    sleep(time: 10, unit: 'SECONDS')

                    projects.each { project ->
                        def status = sh(
                            script: "curl -s -u '${token}:' 'http://localhost:9000/api/qualitygates/project_status?projectKey=${project}' | python3 -c \"import json,sys; print(json.load(sys.stdin)['projectStatus']['status'])\"",
                            returnStdout: true
                        ).trim()
                        echo "Quality Gate for ${project}: ${status}"
                        if (status != 'OK') {
                            error("Quality Gate FAILED for ${project}")
                        }
                    }
                }
            }
        }

        stage('Docker Build') {
            steps {
                script {
                    def services = [
                        [env.BUILD_AUTH,            'auth-service'],
                        [env.BUILD_CLIENT_DATA,     'client-data-service'],
                        [env.BUILD_SCENARIO_ENGINE, 'scenario-engine'],
                        [env.BUILD_AI_AGENT,        'ai-agent-service'],
                        [env.BUILD_NOTIFICATION,    'notification-svc'],
                        [env.BUILD_API_GATEWAY,     'api-gateway'],
                        [env.BUILD_ANALYTICS_SVC,   'analytics-service'],
                        [env.BUILD_ANALYTICS_UI,    'analytics-ui'],
                    ]
                    def builds = [:]
                    services.each { item ->
                        if (item[0] == 'true') {
                            def svc = item[1]
                            builds[svc] = {
                                if (svc == 'api-gateway') {
                                    sh "docker build -t ${REGISTRY}/${svc}:${BUILD_NUMBER} -f ${svc}/Dockerfile ."
                                } else {
                                    sh "docker build -t ${REGISTRY}/${svc}:${BUILD_NUMBER} ${svc}/"
                                }
                            }
                        }
                    }
                    if (builds.size() > 0) {
                        parallel builds
                    }
                }
            }
        }

        stage('Load to kind') {
            steps {
                script {
                    def services = ['auth-service', 'client-data-service', 'scenario-engine',
                                    'ai-agent-service', 'notification-svc', 'api-gateway',
                                    'analytics-service', 'analytics-ui']
                    services.each { svc ->
                        sh "kind load docker-image ${REGISTRY}/${svc}:${BUILD_NUMBER} --name ${KIND_CLUSTER} 2>/dev/null || true"
                    }
                }
            }
        }

        stage('Deploy') {
            when { expression { sh(script: 'kubectl cluster-info --request-timeout=5s', returnStatus: true) == 0 } }
            steps {
                sh 'kubectl apply -k infrastructure/k8s/overlays/dev/'
            }
        }
    }

    post {
        success {
            sh """curl -s -X POST "http://localhost:3000/api/v1/repos/pavel/microservices-lab/statuses/${GIT_COMMIT}" \
                -H "Authorization: token 724ca02a0d33e9429d4ba658d00d495c02bc1443" \
                -H "Content-Type: application/json" \
                -d '{"context":"continuous-integration/jenkins/branch","state":"success","target_url":"${BUILD_URL}","description":"Build passed"}'"""
        }
        failure {
            sh """curl -s -X POST "http://localhost:3000/api/v1/repos/pavel/microservices-lab/statuses/${GIT_COMMIT}" \
                -H "Authorization: token 724ca02a0d33e9429d4ba658d00d495c02bc1443" \
                -H "Content-Type: application/json" \
                -d '{"context":"continuous-integration/jenkins/branch","state":"failure","target_url":"${BUILD_URL}","description":"Build failed"}'"""
        }
    }
}
