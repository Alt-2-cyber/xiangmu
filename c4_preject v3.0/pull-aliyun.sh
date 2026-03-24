#!/bin/bash

# 使用阿里云镜像仓库拉取镜像

echo "============================================================"
echo "使用阿里云镜像仓库"
echo "============================================================"

# 阿里云镜像仓库地址
ALIYUN_REGISTRY="registry.cn-hangzhou.aliyuncs.com"

# 拉取基础镜像
echo "[1] 拉取基础镜像..."

# MySQL
echo "拉取 MySQL..."
docker pull ${ALIYUN_REGISTRY}/library/mysql:8.0
docker tag ${ALIYUN_REGISTRY}/library/mysql:8.0 mysql:8.0

# Redis
echo "拉取 Redis..."
docker pull ${ALIYUN_REGISTRY}/library/redis:7-alpine
docker tag ${ALIYUN_REGISTRY}/library/redis:7-alpine redis:7-alpine

# Zookeeper
echo "拉取 Zookeeper..."
docker pull ${ALIYUN_REGISTRY}/library/zookeeper:3.8
docker tag ${ALIYUN_REGISTRY}/library/zookeeper:3.8 confluentinc/cp-zookeeper:7.4.0

# Kafka
echo "拉取 Kafka..."
docker pull ${ALIYUN_REGISTRY}/library/kafka:latest
docker tag ${ALIYUN_REGISTRY}/library/kafka:latest confluentinc/cp-kafka:7.4.0

# OPA
echo "拉取 OPA..."
docker pull ${ALIYUN_REGISTRY}/library/opa:latest
docker tag ${ALIYUN_REGISTRY}/library/opa:latest openpolicyagent/opa:latest

echo
echo "============================================================"
echo "镜像拉取完成！"
echo "============================================================"
echo "现在可以启动服务："
echo "  docker-compose -f docker-compose.prod.yml up -d"
echo "============================================================"
