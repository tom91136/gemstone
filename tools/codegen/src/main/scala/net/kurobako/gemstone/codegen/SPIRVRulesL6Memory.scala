package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesL6Memory {

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val shaderCapability = Predicate.HasCapability("Shader")

  private val nonPrivateStorageClasses =
    Vector("Uniform", "Workgroup", "CrossWorkgroup", "Generic", "Image", "StorageBuffer")

  private val atomicStorageClasses = Vector(
    "Uniform",
    "StorageBuffer",
    "PhysicalStorageBuffer",
    "Workgroup",
    "CrossWorkgroup",
    "Generic",
    "AtomicCounter",
    "Image",
    "Function"
  )

  private val atomicShaderStorageClasses = atomicStorageClasses.filterNot(_ == "Function")

  private def atomicStorage(opcodes: Vector[String]): Vector[Rule] =
    opcodes.map(opcode => Rule(opcode, "Pointer", atomicPointer, atomicCitation, detail = "storage"))

  private val quadOpcodes = Vector("OpGroupNonUniformQuadBroadcast", "OpGroupNonUniformQuadSwap")

  private val executionScopedOpcodes = Vector(
    "OpGroupNonUniformElect",
    "OpGroupNonUniformAll",
    "OpGroupNonUniformAny",
    "OpGroupNonUniformAllEqual",
    "OpGroupNonUniformBroadcast",
    "OpGroupNonUniformBroadcastFirst",
    "OpGroupNonUniformBallot",
    "OpGroupNonUniformInverseBallot",
    "OpGroupNonUniformBallotBitExtract",
    "OpGroupNonUniformBallotBitCount",
    "OpGroupNonUniformBallotFindLSB",
    "OpGroupNonUniformBallotFindMSB",
    "OpGroupNonUniformShuffle",
    "OpGroupNonUniformShuffleXor",
    "OpGroupNonUniformShuffleUp",
    "OpGroupNonUniformShuffleDown",
    "OpGroupNonUniformIAdd",
    "OpGroupNonUniformFAdd",
    "OpGroupNonUniformIMul",
    "OpGroupNonUniformFMul",
    "OpGroupNonUniformSMin",
    "OpGroupNonUniformUMin",
    "OpGroupNonUniformFMin",
    "OpGroupNonUniformSMax",
    "OpGroupNonUniformUMax",
    "OpGroupNonUniformFMax",
    "OpGroupNonUniformBitwiseAnd",
    "OpGroupNonUniformBitwiseOr",
    "OpGroupNonUniformBitwiseXor",
    "OpGroupNonUniformLogicalAnd",
    "OpGroupNonUniformLogicalOr",
    "OpGroupNonUniformLogicalXor"
  )

  private val atomicPointer = all(
    Predicate.PointerStorageClass(atomicStorageClasses),
    Predicate.Implies(shaderCapability, Predicate.PointerStorageClass(atomicShaderStorageClasses))
  )

  private val atomicCitation: Citation = Citation.core(
    "2.16.1 Universal Validation Rules",
    "",
    "The pointers taken by atomic operation instructions must be a pointer into one of the following Storage " +
      "Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup " +
      "CrossWorkgroup Generic AtomicCounter Image Function"
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l6MemoryModel" -> Vector(
      Rule(
        "OpMemoryModel",
        "MemoryModel",
        all(
          Predicate.Implies(
            Predicate.MemoryModelIs(Vector("Vulkan")),
            Predicate.HasCapability("VulkanMemoryModel")
          ),
          Predicate.Implies(
            Predicate.HasCapability("VulkanMemoryModel"),
            Predicate.MemoryModelIs(Vector("Vulkan"))
          )
        ),
        Citation.core(
          "3.2.4 Memory Model",
          "",
          "This memory model must be declared if and only if the VulkanMemoryModel capability is declared."
        )
      ),
      Rule(
        "OpMemoryModel",
        "MemoryModel",
        Predicate.Implies(Predicate.MemoryModelIs(Vector("Vulkan")), Predicate.VersionAtLeast(1, 3)),
        Citation.quoted(Document.VulkanMemoryModel, "", "", "This extension requires SPIR-V 1.3."),
        detail = "version"
      )
    ),
    "l6MemoryOperands" -> Vector(
      Rule(
        "OpLoad",
        "MemoryAccess",
        all(
          Predicate.MaskExcludes("MakePointerAvailable"),
          Predicate.MaskedPointerStorageClass("Pointer", "NonPrivatePointer", nonPrivateStorageClasses)
        ),
        Citation.core(
          "3.2.25 Memory Operands",
          "",
          "Requires NonPrivatePointer to also be set. Only valid with instructions writing memory."
        )
      ),
      Rule(
        "OpStore",
        "MemoryAccess",
        all(
          Predicate.MaskExcludes("MakePointerVisible"),
          Predicate.MaskedPointerStorageClass("Pointer", "NonPrivatePointer", nonPrivateStorageClasses)
        ),
        Citation.core(
          "3.2.25 Memory Operands",
          "",
          "Requires NonPrivatePointer to also be set. Only valid with instructions reading memory."
        )
      )
    ),
    "l6AtomicStorageLoadStore" -> atomicStorage(Vector("OpAtomicLoad", "OpAtomicStore")),
    "l6AtomicStorageExchange"  -> atomicStorage(
      Vector(
        "OpAtomicExchange",
        "OpAtomicCompareExchange",
        "OpAtomicCompareExchangeWeak",
        "OpAtomicIIncrement",
        "OpAtomicIDecrement",
        "OpAtomicIAdd",
        "OpAtomicISub"
      )
    ),
    "l6AtomicStorageBitwise" -> atomicStorage(
      Vector(
        "OpAtomicSMin",
        "OpAtomicUMin",
        "OpAtomicSMax",
        "OpAtomicUMax",
        "OpAtomicAnd",
        "OpAtomicOr",
        "OpAtomicXor"
      )
    ),
    "l6AtomicStorageFlags" -> atomicStorage(Vector("OpAtomicFlagTestAndSet", "OpAtomicFlagClear")),
    "l6AtomicStorageFloat" -> atomicStorage(Vector("OpAtomicFMinEXT", "OpAtomicFMaxEXT", "OpAtomicFAddEXT")),
    "l6Decorations"        -> Vector(
      Rule(
        "OpDecorate",
        "Decoration",
        Predicate.Implies(
          Predicate.DecorationIs(Vector("Coherent", "Volatile")),
          Predicate.Not(Predicate.MemoryModelIs(Vector("Vulkan")))
        ),
        Citation.core(
          "3.2.19 Decoration",
          "",
          "Coherent is not allowed if the declared memory model is Vulkan."
        )
      ),
      Rule(
        "OpMemberDecorate",
        "Decoration",
        Predicate.Implies(
          Predicate.DecorationIs(Vector("Coherent", "Volatile")),
          Predicate.Not(Predicate.MemoryModelIs(Vector("Vulkan")))
        ),
        Citation.core(
          "3.2.19 Decoration",
          "",
          "Coherent is not allowed if the declared memory model is Vulkan."
        )
      )
    ),
    "l6ExecutionScope" -> executionScopedOpcodes.map(opcode =>
      Rule(
        opcode,
        "Execution",
        Predicate.ScopeIs(Vector("Subgroup")),
        Citation.core(
          "",
          opcode,
          "Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup."
        )
      )
    ),
    "l6QuadExecutionScope" -> quadOpcodes.map(opcode =>
      Rule(
        opcode,
        "Execution",
        Predicate.ScopeIs(Vector("Subgroup")),
        Citation.core(
          "",
          opcode,
          "Execution is a Scope, but has no effect on the behavior of this instruction. It must be Subgroup."
        )
      )
    ),
    "l6RotateExecutionScope" -> Vector(
      Rule(
        "OpGroupNonUniformRotateKHR",
        "Execution",
        Predicate.ScopeIs(Vector("Subgroup", "Workgroup")),
        Citation.quoted(
          Document.SubgroupRotate,
          "",
          "",
          "Execution is a Scope. It must be either Workgroup or Subgroup."
        )
      )
    )
  )
}
