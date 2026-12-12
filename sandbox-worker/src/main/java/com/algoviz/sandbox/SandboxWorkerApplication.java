package com.algoviz.sandbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SandboxWorkerApplication {

    private static final Logger log = LoggerFactory.getLogger(SandboxWorkerApplication.class);

    public static void main(String[] args) {
        SandboxWorkerProperties props = SandboxWorkerProperties.fromEnv(System.getenv());
        log.info(
                "AlgoViz Sandbox Worker starting (redis={}:{}, image={}, maxConcurrent={}, seccomp={})",
                props.redisHost(),
                props.redisPort(),
                props.runtimeImage(),
                props.maxConcurrent(),
                props.seccompProfilePath().isBlank() ? "docker-default" : props.seccompProfilePath());

        DockerProcessRunner runner = new DockerProcessRunner();
        try (RedisSandboxWorkerLoop loop = new RedisSandboxWorkerLoop(props, runner, new ObjectMapper())) {
            Runtime.getRuntime().addShutdownHook(new Thread(loop::close, "sbx-shutdown"));
            loop.run();
        }
    }
}
