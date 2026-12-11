package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.Optional;

/** An image shown on the terminal screen, given by URL or as base64. */
public final class DisplayImageRequest {

  private final String image;
  private final Boolean showCloseButton;

  private DisplayImageRequest(String image, Boolean showCloseButton) {
    this.image = image;
    this.showCloseButton = showCloseButton;
  }

  /**
   * Starts an image request.
   *
   * @param image an http or https URL the terminal downloads, or the image in base64
   * @return the builder
   */
  public static Builder builder(String image) {
    return new Builder(image);
  }

  public String getImage() {
    return image;
  }

  public Optional<Boolean> getShowCloseButton() {
    return Optional.ofNullable(showCloseButton);
  }

  void write(JsonWriter json) {
    json.string("image", image).optionalFlag("showCloseButton", showCloseButton);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof DisplayImageRequest
        && Arrays.equals(values(), ((DisplayImageRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("DisplayImageRequest").add("showCloseButton", showCloseButton).toString();
  }

  private Object[] values() {
    return new Object[] {image, showCloseButton};
  }

  /** Builds a {@link DisplayImageRequest}. */
  public static final class Builder {

    private final String image;
    private Boolean showCloseButton;

    private Builder(String image) {
      if (image == null || image.isEmpty()) {
        throw new TefIPValidationException("image must be a URL or a base64 image");
      }
      this.image = image;
    }

    public Builder showCloseButton(boolean value) {
      showCloseButton = value;
      return this;
    }

    public DisplayImageRequest build() {
      return new DisplayImageRequest(image, showCloseButton);
    }
  }
}
