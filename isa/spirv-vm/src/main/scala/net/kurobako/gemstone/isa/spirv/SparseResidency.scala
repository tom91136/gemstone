package net.kurobako.gemstone.isa.spirv

private[spirv] object SparseResidency {

  def blocks(level: Int, width: Long, height: Long, volume: Boolean, slices: Long): Long = {
    def count(extent: Long, block: Int): Long = (extent + block - 1) / block
    val depth                                 = if (volume) Math.max(1L, slices >> level) else 1L
    val layers                                = if (volume) 1L else slices
    count(width, ImageDescriptor.Sparse.BlockWidth) * count(height, ImageDescriptor.Sparse.BlockHeight) *
      count(depth, ImageDescriptor.Sparse.BlockDepth) * layers
  }

  def words(level: Int, width: Long, height: Long, volume: Boolean, slices: Long): Long =
    (blocks(level, width, height, volume, slices) + 31L) / 32L
}
