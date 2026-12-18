package com.github;

import org.javamoney.moneta.Money;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;
import tools.jackson.databind.ser.std.StdSerializer;

import javax.money.MonetaryAmount;
import java.math.BigDecimal;

@JacksonComponent
public class MoneySerialization {
    static class MonetaryAmountSerializer extends StdSerializer<MonetaryAmount> {
        public MonetaryAmountSerializer() {
            super(MonetaryAmount.class);
        }

        @Override
        public void serialize(MonetaryAmount value, JsonGenerator generator, SerializationContext context) {
            BigDecimal number = value.getNumber().numberValue(BigDecimal.class);
            generator.writeString(number.stripTrailingZeros().toPlainString() + value.getCurrency().getCurrencyCode());
        }
    }

    static class MonetaryAmountDeserializer extends StdDeserializer<MonetaryAmount> {
        public MonetaryAmountDeserializer() {
            super(MonetaryAmount.class);
        }

        @Override
        public MonetaryAmount deserialize(JsonParser parser, DeserializationContext context) {
            String value = parser.getString().trim();
            if (!value.matches("[0-9]{1,9}([.][0-9]{1,2})?EUR")) {
                throw new IllegalArgumentException("Expected an amount in EUR");
            }
            return Money.of(new BigDecimal(value.substring(0, value.length() - 3)), "EUR");
        }
    }
}
