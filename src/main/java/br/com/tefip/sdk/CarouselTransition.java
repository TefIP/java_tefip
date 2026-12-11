package br.com.tefip.sdk;

/** The transition between carousel images. */
public enum CarouselTransition {
  FADE("fade"),
  SLIDE("slide"),
  NONE("none");

  private final String wire;

  CarouselTransition(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static CarouselTransition fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
