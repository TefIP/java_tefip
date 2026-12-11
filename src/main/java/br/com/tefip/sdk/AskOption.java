package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.Optional;

/** One choice of a list or button question. */
public final class AskOption {

  private final long id;
  private final String name;
  private final String value;

  private AskOption(long id, String name, String value) {
    this.id = id;
    this.name = name;
    this.value = value;
  }

  public static AskOption of(long id, String name) {
    return new AskOption(id, Check.text(name, "name"), null);
  }

  /**
   * Creates a choice whose answer differs from the text shown.
   *
   * @param id the choice id
   * @param name the text shown
   * @param value the answer sent back when the choice is picked
   * @return the choice
   */
  public static AskOption of(long id, String name, String value) {
    return new AskOption(id, Check.text(name, "name"), Check.text(value, "value"));
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Optional<String> getValue() {
    return Optional.ofNullable(value);
  }

  void write(JsonWriter json) {
    json.object(
        option -> option.integer("id", id).string("name", name).optionalString("value", value));
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AskOption && Arrays.equals(values(), ((AskOption) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("AskOption").add("id", id).add("name", name).add("value", value).toString();
  }

  private Object[] values() {
    return new Object[] {id, name, value};
  }
}
