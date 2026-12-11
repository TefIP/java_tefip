package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.List;

/** One question to the operator. Fields left out keep the terminal's default. */
public final class AskQuestion {

  private final Long id;
  private final String question;
  private final QuestionType type;
  private final Boolean required;
  private final Integer minLength;
  private final Integer maxLength;
  private final String defaultValue;
  private final String mask;
  private final String regex;
  private final String errorMessage;
  private final List<AskOption> options;

  private AskQuestion(Builder builder) {
    id = builder.id;
    question = builder.question;
    type = builder.type;
    required = builder.required;
    minLength = builder.minLength;
    maxLength = builder.maxLength;
    defaultValue = builder.defaultValue;
    mask = builder.mask;
    regex = builder.regex;
    errorMessage = builder.errorMessage;
    options = builder.options;
  }

  public static Builder builder() {
    return new Builder();
  }

  void write(JsonWriter json) {
    json.object(this::writeFieldsOf);
  }

  void writeFieldsOf(JsonWriter json) {
    json.optionalLong("id", id)
        .optionalString("question", question)
        .optionalString("type", type == null ? null : type.wire())
        .optionalFlag("required", required)
        .optionalInteger("minLength", minLength)
        .optionalInteger("maxLength", maxLength)
        .optionalString("defaultValue", defaultValue)
        .optionalString("mask", mask)
        .optionalString("regex", regex)
        .optionalString("errorMessage", errorMessage);
    if (options != null) {
      json.array("options", options, (item, option) -> option.write(item));
    }
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AskQuestion && Arrays.equals(values(), ((AskQuestion) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("AskQuestion")
        .add("id", id)
        .add("question", question)
        .add("type", type)
        .add("required", required)
        .add("options", options)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      id,
      question,
      type,
      required,
      minLength,
      maxLength,
      defaultValue,
      mask,
      regex,
      errorMessage,
      options
    };
  }

  /** Builds an {@link AskQuestion}. */
  public static final class Builder {

    private Long id;
    private String question;
    private QuestionType type;
    private Boolean required;
    private Integer minLength;
    private Integer maxLength;
    private String defaultValue;
    private String mask;
    private String regex;
    private String errorMessage;
    private List<AskOption> options;

    private Builder() {}

    /**
     * The question id, sent back in its answer.
     *
     * @param value the id
     * @return this builder
     */
    public Builder id(long value) {
      id = value;
      return this;
    }

    public Builder question(String text) {
      question = text;
      return this;
    }

    public Builder type(QuestionType value) {
      type = value;
      return this;
    }

    public Builder required(boolean value) {
      required = value;
      return this;
    }

    public Builder minLength(int value) {
      minLength = value;
      return this;
    }

    public Builder maxLength(int value) {
      maxLength = value;
      return this;
    }

    public Builder defaultValue(String value) {
      defaultValue = value;
      return this;
    }

    public Builder mask(String value) {
      mask = value;
      return this;
    }

    public Builder regex(String value) {
      regex = value;
      return this;
    }

    public Builder errorMessage(String text) {
      errorMessage = text;
      return this;
    }

    /**
     * The choices of a {@link QuestionType#LIST} or {@link QuestionType#BUTTON} question.
     *
     * @param choices at least one choice
     * @return this builder
     */
    public Builder options(List<AskOption> choices) {
      options = Check.nonEmptyCopy(choices, "options");
      return this;
    }

    public AskQuestion build() {
      return new AskQuestion(this);
    }
  }
}
