#!/bin/bash

export JAVA_HOME=/usr/java/jdk1.8.0_181-cloudera
export PATH=$JAVA_HOME/bin:$PATH

export HADOOP_HOME=/opt/cloudera/parcels/CDH-6.3.2-1.cdh6.3.2.p0.1605554
export HADOOP_CONF_DIR=/etc/hadoop/conf.cloudera.yarn
export YARN_CONF_DIR=/etc/hadoop/conf.cloudera.yarn
export PATH=$HADOOP_HOME/bin:$HADOOP_HOME/sbin:$PATH
export HADOOP_CLASSPATH=`$HADOOP_HOME/bin/hadoop classpath`

export FLINK_HOME=/opt/cloudera/parcels/FLINK-1.9.0-csa1.0.0.0-cdh6.3.0
export PATH=$FLINK_HOME/bin:$PATH

DATA_MODEL_IDS=43c4fc709b2648518ce80c7dff52e81a
JOB_NAME=epm-event-flink-test
JAR_PATH=/opt/app/epm-event-flink-3.1.2-SNAPSHOT.jar
CHECKPOINT_DIR=hdfs://172.17.6.247:8020/user/flink/checkpoints

$FLINK_HOME/bin/flink run \
  -ynm $JOB_NAME \
  -m yarn-cluster \
  -d -ys ${YS} -ytm ${YTM} -yjm ${YJM} -yqu ${YQU} \
  $JAR_PATH \
  --dataModelIds $DATA_MODEL_IDS \
  --jobName $JOB_NAME \
  --app.debug false \
  --app.kafka.customer.autoOffsetReset latest \
  --app.checkpoint.rocksdb.dir $CHECKPOINT_DIR \
  --app.parallelism.source 1 \
  --app.parallelism.filter 1 \
  --app.parallelism.enrich 1 \
  --app.parallelism.dynamicKey 1 \
  --app.parallelism.rule 1 \
  --app.parallelism.windowRule 1 \
  --app.parallelism.locationRule 1 \
  --app.parallelism.validate 1 \
  --app.parallelism.sink 1 \
  --app.parallelism.cepProcess 1 \
  --app.parallelism.cepSink 1 \
  --app.filter.enabled true \
  --app.enrich.enabled false \
  --app.rule.enabled true \
  --app.windowRule.enabled true \
  --app.locationRule.enabled true \
  --app.validateProcess.enabled true \
  --app.sink.enabled true \
  --app.cep.enabled true \
  --app.output.kafka.bootstrapServers 172.17.5.142:9092\
  --app.redis.hosts 172.17.5.142:8002 \
  --app.redis.password redis-Bonc@1234 \
  --app.redis.timeout 30000 \
  --app.redis.mode cluster \
  --app.redis.maxTotal 1 \
  --app.redis.maxIdle 1 \
  --app.redis.minIdle 1 \
  --app.redis.maxWaitMillis 30000 \
  --app.redis.testOnBorrow true