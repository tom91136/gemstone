package net.kurobako.gemstone.isa.spirv.graphics

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

/** The shader modules one graphics runtime has loaded, keyed by their image so a draw submission reuses the module an
  * earlier submission or a shader preparation validated.
  */
private[spirv] final class ShaderPrograms(strict: Boolean) {
  private val programs = mutable.Map.empty[Vec[Byte], Either[Fault, VMProgram]]

  def load(image: Vec[Byte], workgroups: Workgroups): Either[Fault, VMProgram] =
    programs.getOrElseUpdate(
      image,
      ISA.decode(image).left.map(error => Fault.InvalidRequest(error.message))
        .flatMap(LoadedProgram.load(_, Validation.Environment.VulkanGraphics, workgroups, strict))
    )
}
