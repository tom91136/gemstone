#pragma once

#include <array>
#include <cstddef>
#include <cstdint>
#include <optional>
#include <string_view>

namespace gemstone::hsa::images {

/** The resource descriptor layouts, as the VM decodes them per target generation. */
enum class Generation { GFX8, GFX9, GFX10, GFX103, GFX11, GFX12 };

Generation generation(std::string_view target);

/** The texel layouts compute images and typed buffers take, by their channel widths from x. */
enum class Layout { X8, X16, X8Y8, X32, X16Y16, X8Y8Z8W8, X32Y32, X16Y16Z16W16, X32Y32Z32W32 };

/** The numeric format values GFX6-GFX9 use; the unified tables of later generations are derived from them. */
enum class Number : uint32_t { Unorm = 0, Snorm = 1, Uint = 4, Sint = 5, Float = 7 };

struct Format {
  Layout layout;
  Number number;
  uint32_t bytes;
  uint32_t channels;
  uint32_t channelType;  // hsa_ext_image_channel_type_t, which HIP's surface functions read back
  uint32_t channelOrder; // hsa_ext_image_channel_order_t
};

enum class Kind { Signed, Unsigned, Float };

/** A HIP channel format description: each channel's bits, zero where absent, and how they read. */
struct Channels {
  int x, y, z, w;
  Kind kind;
};

/** The format a channel description names, normalised integers read as floats when `normalised`. */
std::optional<Format> format(const Channels &desc, bool normalised);

/** The format an hsa_ext_image_channel_type_t and hsa_ext_image_channel_order_t name: R, RG or RGBA channels. */
std::optional<Format> format(uint32_t channelType, uint32_t channelOrder);

/**
 * The bytes of a texel of `format` holding `components`, x to w: four floats for a normalised or float format and four
 * integers for an integer one. Normalised channels round half away from zero, integers saturate and halves round to
 * nearest even.
 */
std::array<uint8_t, 16> texel(const Format &format, const std::array<uint32_t, 4> &components);

/** SQ_RSRC_IMG_* resource types. */
enum class ImageType : uint32_t { Line = 8, Plane = 9, Volume = 10, Lines = 12, Planes = 13 };

/** Rows of a linear image start 256-byte aligned, as the VM addresses them. */
constexpr size_t RowAlignment = 256;

constexpr size_t rowPitch(size_t width, uint32_t bytes) { return ((width * bytes) + RowAlignment - 1) / RowAlignment * RowAlignment; }

/**
 * The eight-dword descriptor of a linear image at `base`, which must be 256-byte aligned, `depth` its depth or its
 * layer count, `pitch` its row pitch in bytes, and `levels` its mip levels, laid out as `level` places them. A GFX9
 * descriptor of one of those levels names it in `only`.
 */
std::array<uint32_t, 8> image(Generation generation, uint64_t base, const Format &format, ImageType type, size_t width, size_t height,
                              size_t depth, size_t pitch, uint32_t levels = 1, std::optional<uint32_t> only = std::nullopt);

/**
 * Mip level `index` of a linear image: its dimensions, depth or layer count, row pitch, byte offset from the base, and
 * the rows from one of its slices to the next.
 */
struct Level {
  size_t width, height, depth, pitch, offset, sliceRows;
};

/**
 * Level `index` of a linear image of `levels` mip levels, level 0 `width` by `height` by `depth` (or layers), as the VM
 * addresses them. On GFX9 every level takes level 0's row pitch and each slice holds the whole mip chain; on other
 * generations each level's rows are 256-byte aligned, its slices follow each other, and each level starts 256-byte
 * aligned after the last.
 */
Level level(Generation generation, const Format &format, ImageType type, size_t width, size_t height, size_t depth, uint32_t levels,
            uint32_t index);

size_t bytes(Generation generation, const Format &format, ImageType type, size_t width, size_t height, size_t depth, uint32_t levels);

/** The most mip levels an image of these dimensions has: down to a texel in each dimension. */
uint32_t levels(ImageType type, size_t width, size_t height, size_t depth);

/** How a coordinate beyond an image is addressed, as the sampler descriptor's clamp modes number them. */
enum class AddressMode : uint32_t {
  Wrap = 0,
  Mirror = 1,
  ClampLastTexel = 2,
  MirrorOnceLastTexel = 3,
  ClampHalfBorder = 4,
  MirrorOnceHalfBorder = 5,
  ClampBorder = 6,
  MirrorOnceBorder = 7
};

enum class Filter : uint32_t { Point = 0, Linear = 1 };

enum class MipFilter : uint32_t { None = 0, Point = 1, Linear = 2 };

/** A sampler: address modes and filters in the order the sampler descriptor names them, and its level range in mip levels. */
struct Sampler {
  std::array<AddressMode, 3> address;
  Filter filter;
  MipFilter mip;
  bool normalised;
  float minLod, maxLod, lodBias;
};

/** The four-dword sampler descriptor of `sampler`: transparent black border, one filter for magnification and minification. */
std::array<uint32_t, 4> sampler(Generation generation, const Sampler &sampler);

/** The four-dword descriptor of `records` elements of `format` at `base`, indexed by element. */
std::array<uint32_t, 4> buffer(Generation generation, uint64_t base, const Format &format, size_t records);

} // namespace gemstone::hsa::images
