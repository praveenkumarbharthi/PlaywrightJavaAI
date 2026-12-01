package com.api.automation.data;

import com.api.automation.model.Address;
import com.api.automation.model.Company;
import com.api.automation.model.Geo;
import com.api.automation.model.Post;
import com.api.automation.model.User;
import net.datafaker.Faker;

public final class TestData {
    private static final Faker FAKER = new Faker();

    private TestData() {
    }

    public static Post post() {
        return post(FAKER.number().numberBetween(1, 10));
    }

    public static Post post(long userId) {
        return Post.of(userId, FAKER.lorem().sentence(4), FAKER.lorem().paragraph(2));
    }

    public static User user() {
        return new User(
                (long) FAKER.number().numberBetween(1, 10),
                FAKER.name().fullName(),
                FAKER.internet().username(),
                FAKER.internet().emailAddress(),
                new Address(
                        FAKER.address().streetAddress(),
                        "Suite " + FAKER.number().digits(3),
                        FAKER.address().city(),
                        FAKER.address().zipCode(),
                        new Geo(FAKER.address().latitude(), FAKER.address().longitude())),
                FAKER.phoneNumber().phoneNumber(),
                FAKER.internet().url(),
                new Company(FAKER.company().name(), FAKER.company().catchPhrase(), FAKER.company().bs()));
    }
}
