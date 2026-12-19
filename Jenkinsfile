pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
    }

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Окружение автосервиса'
        )
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Validate Environment') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error("Неподдерживаемое окружение: ${params.APP_ENV}")
                    }
                }
            }
        }

        stage('Build') {
            steps {
                bat '"C:\\Users\\Admin\\apache-maven-3.9.9\\bin\\mvn.cmd" compile'
            }
        }

        stage('Static Analysis') {
            steps {
                bat '"C:\\Users\\Admin\\apache-maven-3.9.9\\bin\\mvn.cmd" checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat '"C:\\Users\\Admin\\apache-maven-3.9.9\\bin\\mvn.cmd" test'
            }
        }

        stage('Package') {
            steps {
                bat '"C:\\Users\\Admin\\apache-maven-3.9.9\\bin\\mvn.cmd" package -DskipTests'
            }
        }

        stage('Inspect Target') {
            steps {
                echo 'Contents of target directory:'
                bat 'dir target'

                echo 'Created JAR files:'
                bat 'dir /b target\\*.jar'
            }
        }

        stage('Check Configuration') {
            steps {
                script {
                    withEnv(["APP_ENV=${params.APP_ENV}"]) {
                        bat(
                            encoding: 'UTF-8',
                            script: '''
                                @echo off
                                chcp 65001 > nul
                                java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dapp.config=config\\%APP_ENV%.properties -jar target\\autoservice-1.0-SNAPSHOT.jar --check-config
                            '''
                        )
                    }
                }
            }
        }

        stage('Demo With Credential') {
            steps {
                script {
                    withEnv(["APP_ENV=${params.APP_ENV}"]) {
                        withCredentials([
                            string(
                                credentialsId: 'autoservice-status-key',
                                variable: 'STATUS_KEY'
                            )
                        ]) {
                            bat(
                                encoding: 'UTF-8',
                                script: '''
                                    @echo off
                                    chcp 65001 > nul
                                    java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dapp.config=config\\%APP_ENV%.properties -jar target\\autoservice-1.0-SNAPSHOT.jar
                                '''
                            )
                        }
                    }
                }
            }
        }
    }
}
