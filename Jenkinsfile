pipeline {
  agent any
  tools { jdk 'jdk17'; maven 'maven3' }
  stages {
    stage('API tests') { steps { sh 'mvn -B clean test' } }
    stage('UI tests') { steps { sh 'mvn -B test -Dsuite=testng-ui.xml' } }
  }
  post {
    always {
      junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
      archiveArtifacts artifacts: 'target/allure-results/**', allowEmptyArchive: true
    }
  }
}
