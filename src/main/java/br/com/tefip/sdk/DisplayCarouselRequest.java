package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.List;

/** Images shown one after the other on the terminal screen. */
public final class DisplayCarouselRequest {

  private final List<String> images;
  private final Integer intervalMs;
  private final CarouselTransition transition;
  private final String backgroundColor;
  private final Boolean showCloseButton;

  private DisplayCarouselRequest(Builder builder) {
    images = builder.images;
    intervalMs = builder.intervalMs;
    transition = builder.transition;
    backgroundColor = builder.backgroundColor;
    showCloseButton = builder.showCloseButton;
  }

  /**
   * Starts a carousel.
   *
   * @param images at least one image, each an http or https URL or base64
   * @return the builder
   */
  public static Builder builder(List<String> images) {
    return new Builder(images);
  }

  public List<String> getImages() {
    return images;
  }

  void write(JsonWriter json) {
    json.array("images", images, JsonWriter::value)
        .optionalInteger("intervalMs", intervalMs)
        .optionalString("transition", transition == null ? null : transition.wire())
        .optionalString("backgroundColor", backgroundColor)
        .optionalFlag("showCloseButton", showCloseButton);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof DisplayCarouselRequest
        && Arrays.equals(values(), ((DisplayCarouselRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("DisplayCarouselRequest")
        .add("images", images.size())
        .add("intervalMs", intervalMs)
        .add("transition", transition)
        .toString();
  }

  private Object[] values() {
    return new Object[] {images, intervalMs, transition, backgroundColor, showCloseButton};
  }

  /** Builds a {@link DisplayCarouselRequest}. */
  public static final class Builder {

    private final List<String> images;
    private Integer intervalMs;
    private CarouselTransition transition;
    private String backgroundColor;
    private Boolean showCloseButton;

    private Builder(List<String> images) {
      this.images = Check.nonEmptyCopy(images, "images");
    }

    /**
     * How long each image stays on screen.
     *
     * @param milliseconds the time in milliseconds
     * @return this builder
     */
    public Builder intervalMs(int milliseconds) {
      intervalMs = milliseconds;
      return this;
    }

    public Builder transition(CarouselTransition value) {
      transition = value;
      return this;
    }

    public Builder backgroundColor(String color) {
      backgroundColor = color;
      return this;
    }

    public Builder showCloseButton(boolean value) {
      showCloseButton = value;
      return this;
    }

    public DisplayCarouselRequest build() {
      return new DisplayCarouselRequest(this);
    }
  }
}
