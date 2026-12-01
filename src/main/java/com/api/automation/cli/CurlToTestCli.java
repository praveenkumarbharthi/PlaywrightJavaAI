package com.api.automation.cli;

import com.api.automation.client.PlaywrightApiClient;
import com.api.automation.generator.PlaywrightTestGenerator;
import com.api.automation.model.ApiSnapshot;
import com.api.automation.model.ParsedCurl;
import com.api.automation.parser.CurlParser;
import com.api.automation.security.SecretMasker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CurlToTestCli {
    private static final Logger LOG = LoggerFactory.getLogger(CurlToTestCli.class);

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Usage: mvn -q exec:java -Dexec.args=\"--curl 'curl https://...' | --file path/to/curl.txt\"");
            System.exit(1);
        }
        run(args, Path.of("."));
    }

    static void run(String[] args, Path projectRoot) throws Exception {
        String curl = readCurl(args);
        ParsedCurl parsed = new CurlParser().parse(curl);
        LOG.info("Parsed {} {}", parsed.method(), SecretMasker.url(parsed.url()));

        try (PlaywrightApiClient client = new PlaywrightApiClient()) {
            ApiSnapshot snapshot = client.execute(parsed);
            LOG.info("Live response HTTP {} in {} ms", snapshot.status(), snapshot.elapsedMs());
            PlaywrightTestGenerator.GeneratedTest generated = new PlaywrightTestGenerator().generate(snapshot);

            Path output = projectRoot.resolve(generated.relativePath());
            Files.createDirectories(output.getParent());
            Files.writeString(output, generated.source(), StandardCharsets.UTF_8);
            LOG.info("Wrote {}", output);

            if (generated.schemaJson() != null) {
                Path schema = projectRoot.resolve(generated.schemaPath());
                Files.createDirectories(schema.getParent());
                Files.writeString(schema, generated.schemaJson(), StandardCharsets.UTF_8);
                LOG.info("Wrote contract {}", schema);
            }

            System.out.println("Generated " + generated.relativePath());
            System.out.println("Live status " + snapshot.status() + " in " + snapshot.elapsedMs() + " ms");
            if (generated.schemaPath() != null) {
                System.out.println("Schema " + generated.schemaPath());
            }
            System.out.println("Masked request headers: " + SecretMasker.headers(parsed.headers()));
        }
    }

    private static String readCurl(String[] args) throws Exception {
        for (int i = 0; i < args.length; i++) {
            if ("--file".equals(args[i]) && i + 1 < args.length) {
                return Files.readString(Path.of(args[i + 1]));
            }
            if ("--curl".equals(args[i]) && i + 1 < args.length) {
                return args[i + 1];
            }
        }
        return String.join(" ", args);
    }
}
