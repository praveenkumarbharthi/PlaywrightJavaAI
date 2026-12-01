package com.api.automation.data;

import com.api.automation.json.JsonSupport;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.type.TypeFactory;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

public final class TestDataLoader {
    private static final TypeFactory TYPES = TypeFactory.defaultInstance();
    private static final CsvMapper CSV = new CsvMapper();

    private TestDataLoader() {
    }

    public static <T> T json(String resource, Class<T> type) {
        try (InputStream in = open(resource)) {
            return JsonSupport.mapper().readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read JSON test data from " + resource, e);
        }
    }

    public static <T> List<T> jsonList(String resource, Class<T> elementType) {
        JavaType type = TYPES.constructCollectionType(List.class, elementType);
        try (InputStream in = open(resource)) {
            return JsonSupport.mapper().readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read JSON test data from " + resource, e);
        }
    }

    public static <T> List<T> csv(String resource, Class<T> elementType) {
        CsvSchema schema = CsvSchema.emptySchema().withHeader();
        try (InputStream in = open(resource);
             MappingIterator<T> rows = CSV.readerFor(elementType).with(schema).readValues(in)) {
            return rows.readAll();
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read CSV test data from " + resource, e);
        }
    }

    private static InputStream open(String resource) {
        String path = resource.startsWith("/") ? resource.substring(1) : resource;
        InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalArgumentException("Missing test data resource: " + resource);
        }
        return in;
    }
}
