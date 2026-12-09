pipeline {
  agent { label 'ec2-agent' }

  environment {
    BACKEND_IMAGE = "ghcr.io/vutlhari-proj/icanon-backend"
    PYTHON_IMAGE  = "ghcr.io/vutlhari-proj/icanon-python-api"
    AI_AGENT_IMAGE = "ghcr.io/vutlhari-proj/icanon-ai-agent"
  }

  stages {

    stage('Detect Changes') {
      steps {
        script {
          def changedFiles = sh(
            script: 'git diff --name-only HEAD~1 HEAD',
            returnStdout: true
          ).trim()

          env.BUILD_BACKEND = changedFiles.contains('backend/')    ? 'true' : 'false'
          env.BUILD_PYTHON  = changedFiles.contains('python_api/') ? 'true' : 'false'
          env.BUILD_AI_AGENT = changedFiles.contains('ai_agent/') ? 'true' : 'false'

          echo "Build Backend: ${env.BUILD_BACKEND}"
          echo "Build Python API: ${env.BUILD_PYTHON}"
          echo "Build Ai Agent: ${env.BUILD_AI_AGENT}"
        }
      }
    }

    stage('Set Tags') {
      steps {
        script {
          def tagVersion = sh(
            script: 'git rev-parse --short HEAD',
            returnStdout: true
          ).trim()

          if (env.BRANCH_NAME == 'main') {
            env.TAG_LATEST = 'latest'
            env.TAG_VERSION = "main-${tagVersion}"
            env.IS_PROD = 'true'
          } else if (env.BRANCH_NAME == 'develop') {
            env.TAG_LATEST = 'develop-latest'
            env.TAG_VERSION = "develop-${tagVersion}"
            env.IS_PROD = 'false'
          }
        }
      }
    }

    stage('Build & Push Backend') {
      when {
        expression { env.BUILD_BACKEND == 'true' }
      }
      steps {
        withCredentials([
          string(credentialsId: 'GHCR_USERNAME', variable: 'GHCR_USER'),
          string(credentialsId: 'GHCR_TOKEN',    variable: 'GHCR_PASS')
        ]) {
          sh '''
            echo $GHCR_PASS | docker login ghcr.io \
                -u $GHCR_USER --password-stdin

            docker build -t $BACKEND_IMAGE:$TAG_LATEST \
                         -t $BACKEND_IMAGE:$TAG_VERSION \
                         ./backend/icanon-backend

            docker push $BACKEND_IMAGE:$TAG_LATEST
            docker push $BACKEND_IMAGE:$TAG_VERSION
          '''
          pruneOldImages(env.BACKEND_IMAGE, env.BRANCH_NAME)
        }
      }
    }

    stage('Build & Push Python API') {
      when {
        expression { env.BUILD_PYTHON == 'true' }
      }
      steps {
        withCredentials([
          string(credentialsId: 'GHCR_USERNAME', variable: 'GHCR_USER'),
          string(credentialsId: 'GHCR_TOKEN',    variable: 'GHCR_PASS')
        ]) {
          sh '''
            echo $GHCR_PASS | docker login ghcr.io \
                -u $GHCR_USER --password-stdin

            docker build -t $PYTHON_IMAGE:$TAG_LATEST \
                         -t $PYTHON_IMAGE:$TAG_VERSION \
                         ./python_api

            docker push $PYTHON_IMAGE:$TAG_LATEST
            docker push $PYTHON_IMAGE:$TAG_VERSION
          '''
          pruneOldImages(env.PYTHON_IMAGE, env.BRANCH_NAME)
        }
      }
    }

    stage('Build & Push Ai Agent') {
      when {
        expression { env.BUILD_AI_AGENT == 'true' }
      }
      steps {
        withCredentials([
          string(credentialsId: 'GHCR_USERNAME', variable: 'GHCR_USER'),
          string(credentialsId: 'GHCR_TOKEN',    variable: 'GHCR_PASS')
        ]) {
          sh '''
            echo $GHCR_PASS | docker login ghcr.io \
                -u $GHCR_USER --password-stdin

            docker build -t $AI_AGENT_IMAGE:$TAG_LATEST \
                         -t $AI_AGENT_IMAGE:$TAG_VERSION \
                         ./ai_agent

            docker push $AI_AGENT_IMAGE:$TAG_LATEST
            docker push $AI_AGENT_IMAGE:$TAG_VERSION
          '''
          pruneOldImages(env.AI_AGENT_IMAGE, env.BRANCH_NAME)
        }
      }
    }
    
    stage('Deploy to EC2') {
      when {
        allOf {
          branch 'main'
          anyOf {
            expression { env.BUILD_BACKEND == 'true' }
            expression { env.BUILD_PYTHON  == 'true' }
            expression { env.BUILD_AI_AGENT == 'true' }
          }
        }
      }
      steps {
        withCredentials([
          string(credentialsId: 'GHCR_USERNAME', variable: 'GHCR_USER'),
          string(credentialsId: 'GHCR_TOKEN',    variable: 'GHCR_PASS'),
          sshUserPrivateKey(credentialsId: 'EC2_SSH_KEY', keyFileVariable: 'SSH_KEY')
        ]) {
          sh '''
            scp -i $SSH_KEY -o StrictHostKeyChecking=no \
                docker/docker-compose.prod.yml \
                ubuntu@13.51.115.208:/home/ubuntu/icanon/docker-compose.yml

            ssh -i $SSH_KEY -o StrictHostKeyChecking=no \
                ubuntu@13.51.115.208 \
                "cd /home/ubuntu/icanon && \
                 echo $GHCR_PASS | docker login ghcr.io \
                     -u $GHCR_USER --password-stdin && \
                 docker compose pull && \
                 docker compose up -d"
          '''
        }
      }
    }
  }

  post {
    always {
      sh 'docker logout ghcr.io'
    }
  }
}

def pruneOldImages(String image, String branch) {
  def prefix = branch == 'main' ? 'main-' : 'develop-'
  def imageName = image.split('/').last()

  withCredentials([
    string(credentialsId: 'GHCR_TOKEN', variable: 'GHCR_PASS')
  ]) {
    // Write python script to a file first
    writeFile file: 'prune.py', text: """
import sys, json, urllib.request, os

token = os.environ['GHCR_PASS']
image_name = os.environ['IMAGE_NAME']
prefix = os.environ['PREFIX']

with open('versions.json') as f:
    versions = json.load(f)

def delete_version(version_id):
    url = f'https://api.github.com/user/packages/container/{image_name}/versions/{version_id}'
    req = urllib.request.Request(url, method='DELETE')
    req.add_header('Authorization', f'Bearer {token}')
    req.add_header('Accept', 'application/vnd.github+json')
    try:
        urllib.request.urlopen(req)
        print(f'Deleted version ID: {version_id}')
    except Exception as e:
        print(f'Failed to delete {version_id}: {e}')

# 1. Delete untagged versions
untagged = [
    v for v in versions
    if not v.get('metadata', {}).get('container', {}).get('tags', [])
]
print(f'Found {len(untagged)} untagged versions to clean up')
for v in untagged:
    delete_version(v['id'])

# 2. Prune old versioned tags keeping newest 2
protected = ['latest', 'develop-latest']
matched = [
    v for v in versions
    if any(t.startswith(prefix) for t in v.get('metadata', {}).get('container', {}).get('tags', []))
    and not any(t in protected for t in v.get('metadata', {}).get('container', {}).get('tags', []))
]
matched.sort(key=lambda v: v['created_at'])

to_delete = matched[:-2] if len(matched) > 2 else []
print(f'Found {len(matched)} versioned tags, deleting {len(to_delete)} oldest')
for v in to_delete:
    print(f'Deleting: {v["metadata"]["container"]["tags"]}')
    delete_version(v['id'])
"""

    sh """
      curl -s \
        -H "Authorization: Bearer \$GHCR_PASS" \
        -H "Accept: application/vnd.github+json" \
        "https://api.github.com/user/packages/container/${imageName}/versions" \
        > versions.json

      IMAGE_NAME=${imageName} PREFIX=${prefix} python3 prune.py

      rm -f versions.json prune.py
    """
  }
}
