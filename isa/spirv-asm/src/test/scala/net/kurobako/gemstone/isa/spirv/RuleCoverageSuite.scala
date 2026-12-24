package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class RuleCoverageSuite extends Suite {

  private case class Case(
      opcode: String,
      changes: Vector[(Int, String)],
      expected: Vector[String],
      environment: Validation.Environment,
      witness: String = ""
  )

  private object Case {
    def apply(opcode: String, changes: Vector[(Int, String)], expected: Vector[String]): Case =
      Case(opcode, changes, expected, Validation.Environment.VulkanCompute)
    def apply(opcode: String, changes: Vector[(Int, String)], expected: Vector[String], witness: String): Case =
      Case(opcode, changes, expected, Validation.Environment.VulkanCompute, witness)
    def apply(rule: String, opcode: String, index: Int, breaking: String): Case =
      Case(opcode, Vector(index -> breaking), Vector(rule))
    def apply(
        rule: String,
        opcode: String,
        index: Int,
        breaking: String,
        also: Vector[(Int, String)]
    ): Case =
      Case(opcode, also :+ (index -> breaking), Vector(rule))
    def apply(rule: String, opcode: String, changes: Vector[(Int, String)]): Case =
      Case(opcode, changes, Vector(rule))
  }

  private val base =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%ptr = OpTypePointer Function %int
      |%fptr = OpTypePointer Function %float
      |%wgptr = OpTypePointer Workgroup %int
      |%privptr = OpTypePointer Private %int
      |%fn = OpTypeFunction %void
      |%one = OpConstant %int 1
      |%specValue = OpSpecConstant %int 1
      |%nullValue = OpConstantNull %int
      |%fval = OpConstant %float 1.0
      |%yes = OpConstantTrue %bool
      |%scope = OpConstant %int 2
      |%subgroup = OpConstant %int 3
      |%device = OpConstant %int 1
      |%scope64 = OpConstant %long 2
      |%notscope = OpConstant %int 9
      |%sem = OpConstant %int 264
      |%unknown_sem = OpConstant %int 65536
      |%struct = OpTypeStruct %int %float
      |%sptr = OpTypePointer Function %struct
      |%elem = OpTypePointer Function %int
      |%pptr = OpTypePointer Private %int
      |%cptr = OpTypePointer CrossWorkgroup %int
      |%gptr = OpTypePointer Generic %int
      |%uptr = OpTypeUntypedPointerKHR Function
      |%upriv = OpTypeUntypedPointerKHR Private
      |%ugptr = OpTypeUntypedPointerKHR Generic
      |%vivec2 = OpTypeVector %int 2
      |%vec2f = OpTypeVector %float 2
      |%rt = OpTypeRuntimeArray %int
      |%rtstruct = OpTypeStruct %int %rt
      |%rtptr = OpTypePointer Function %rt
      |%zero = OpConstant %int 0
      |%five = OpConstant %int 5
      |%vsint = OpTypeInt 32 1
      |%minus = OpConstant %vsint -1

      |%wgvar = OpVariable %wgptr Workgroup
      |%privvar = OpVariable %privptr Private
      |""".stripMargin

  private val vulkanBase =
    s"""OpCapability VulkanMemoryModel
       |OpMemoryModel Logical Vulkan
       |$base""".stripMargin

  private val vector             = "%vec4 = OpTypeVector %float 4\n"
  private val functionHead       = s"$base%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val functionTail       = "\nOpReturn\nOpFunctionEnd\n"
  private val variableHead       = s"$functionHead%var = OpVariable %ptr Function\n"
  private val floatVariableHead  = s"$functionHead%fvar = OpVariable %fptr Function\n"
  private val vectorHead         = s"$base$vector%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val vectorVariableHead = s"$vectorHead%var = OpVariable %ptr Function\n%vu = OpUndef %vec4\n"
  private val compositeHead      = s"$functionHead%sv = OpUndef %struct\n"
  private val memoryHead         =
    s"$variableHead%rtvar = OpVariable %rtptr Function\n%fvar = OpVariable %fptr Function\n%uvar = OpUntypedVariableKHR %uptr Function %int\n"
  private val structHead  = s"$functionHead%svar = OpVariable %sptr Function\n"
  private val shuffleHead = s"$vectorHead%v4a = OpUndef %vec4\n%iv2 = OpUndef %vivec2\n"
  private val untypedHead =
    s"$functionHead%uvar = OpUntypedVariableKHR %uptr Function %struct\n%sv = OpUndef %struct\n"
  private val logicalHead =
    s"$base%logicalB = OpTypeStruct %int %float\n%logicalC = OpTypeStruct %int %long\n" +
      "%main = OpFunction %void None %fn\n%entry = OpLabel\n%sv = OpUndef %struct\n"
  private val struct3Head =
    s"$base%struct3 = OpTypeStruct %int %float %int\n%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val untypedInitHead =
    s"$base%structNull = OpConstantNull %struct\n%sv = OpUndef %struct\n" +
      "%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val untypedNoTypeHead =
    s"$base%uuni = OpTypeUntypedPointerKHR Uniform\n%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val undefIntHead  = s"$functionHead%undefInt = OpUndef %int\n"
  private val struct3Base   = s"$base%struct3 = OpTypeStruct %int %float %int\n"
  private val parameterBase =
    s"$base%fnParam = OpTypeFunction %void %int\n%main = OpFunction %void None %fnParam\n" +
      "%param = OpFunctionParameter %int\n%entry = OpLabel\nOpReturn\nOpFunctionEnd\n"
  private val returnHead =
    s"$base%undefVoid = OpUndef %void\n%fnInt = OpTypeFunction %int\n%main = OpFunction %int None %fnInt\n" +
      "%entry = OpLabel\n"
  private val callHead =
    s"$base%fnParam = OpTypeFunction %void %int\n%main = OpFunction %void None %fnParam\n" +
      "%param = OpFunctionParameter %int\n%entry = OpLabel\n"
  private val constantCompositeHead =
    s"""$base%two = OpConstant %int 2
       |%three = OpConstant %int 3
       |%arr2 = OpTypeArray %int %two
       |%arr3 = OpTypeArray %int %three
       |%mat2 = OpTypeMatrix %vec2f 2
       |%mat3 = OpTypeMatrix %vec2f 3
       |%vec4 = OpTypeVector %float 4
       |%struct3 = OpTypeStruct %int %float %int
       |%v2c = OpConstantComposite %vec2f %fval %fval
       |""".stripMargin
  private val arraySpecHead =
    s"$base%specTwo = OpSpecConstant %int 2\n%arrSpec = OpTypeArray %int %specTwo\n"
  private val prefetchHead =
    s"$functionHead%nullInt = OpConstantNull %int\n%specOne = OpSpecConstant %int 1\n%undefInt = OpUndef %int\n"
  private val vulkanFunctionHead = s"$vulkanBase%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val shaderVariableHead = s"OpCapability Shader\n$variableHead"

  private val l2Types =
    """%sint = OpTypeInt 32 1
      |%char = OpTypeInt 8 0
      |%double = OpTypeFloat 64
      |%bf32 = OpTypeFloat 32 BFloat16KHR
      |%genptr = OpTypePointer Generic %int
      |%ptrPrivate = OpTypePointer Private %int
      |%ivec4 = OpTypeVector %int 4
      |%ivec2 = OpTypeVector %int 2
      |%bvec4 = OpTypeVector %bool 4
      |%svec4 = OpTypeVector %sint 4
      |%lvec4 = OpTypeVector %long 4
      |%vec3 = OpTypeVector %float 3
      |%mat4 = OpTypeMatrix %vec4 4
      |%mat4i = OpTypeMatrix %ivec4 4
      |%mat3 = OpTypeMatrix %vec3 3
      |%struct2 = OpTypeStruct %int %int
      |%struct2f = OpTypeStruct %float %float
      |%lone = OpConstant %long 1
      |%sone = OpConstant %sint 1
      |%dval = OpConstant %double 1.0
      |%bf32val = OpConstant %bf32 !0x3f800000
      |""".stripMargin

  private val l2Head =
    s"""$base$vector$l2Types%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |%genval = OpUndef %genptr
       |%vec = OpUndef %vec4
       |%vec3val = OpUndef %vec3
       |%ivec = OpUndef %ivec4
       |%ivec2val = OpUndef %ivec2
       |%bval = OpUndef %bvec4
       |%svec = OpUndef %svec4
       |%lvec4val = OpUndef %lvec4
       |%mat = OpUndef %mat4
       |%mat3val = OpUndef %mat3
       |""".stripMargin

  private val imageCapabilities =
    """OpCapability StorageImageReadWithoutFormat
      |OpCapability StorageImageWriteWithoutFormat
      |""".stripMargin

  private val bf16Head =
    s"$functionHead%short = OpTypeInt 16 0\n%shortVal = OpUndef %short\n%vec2fVal = OpUndef %vec2f\n%vivec2Val = OpUndef %vivec2\n"

  private val imageBase =
    s"""$imageCapabilities$base%v2int = OpTypeVector %int 2
       |%v3int = OpTypeVector %int 3
       |%v4int = OpTypeVector %int 4
       |%v2float = OpTypeVector %float 2
       |%v2double = OpTypeVector %double 2
       |%half = OpTypeFloat 16
       |%v2half = OpTypeVector %half 2
       |%v3float = OpTypeVector %float 3
       |%v4float = OpTypeVector %float 4
       |%double = OpTypeFloat 64
       |%img = OpTypeImage %float 2D 0 0 0 1 Unknown
       |%imgBuffer = OpTypeImage %float Buffer 0 0 0 1 Unknown
       |%imgStorage = OpTypeImage %float 2D 0 0 0 2 Unknown
       |%imgMS = OpTypeImage %float 2D 0 0 1 1 Unknown
       |%si = OpTypeSampledImage %img
       |%imgDepth = OpTypeImage %float 2D 1 0 0 1 Unknown
       |%imgDepthVal = OpUndef %imgDepth
       |%siDepth = OpTypeSampledImage %imgDepth
       |%siMS = OpTypeSampledImage %imgMS
       |%sampler = OpTypeSampler
       |%imagePtr = OpTypePointer UniformConstant %img
       |%texelPtr = OpTypePointer Image %float
       |%imgVal = OpUndef %img
       |%imgStorageVal = OpUndef %imgStorage
       |%imgMSVal = OpUndef %imgMS
       |%imgBufferVal = OpUndef %imgBuffer
       |%siVal = OpUndef %si
       |%sampVal = OpUndef %sampler
       |%imagePtrVal = OpUndef %imagePtr
       |%imgInt = OpTypeImage %int 2D 0 0 0 1 Unknown
       |%imageIntPtr = OpTypePointer UniformConstant %imgInt
       |%imageIntPtrVal = OpUndef %imageIntPtr
       |%intPtr = OpTypePointer UniformConstant %int
       |%intPtrVal = OpUndef %intPtr
       |%ptrVal = OpUndef %ptr
       |%texelPtrVal = OpUndef %texelPtr
       |%v2intVal = OpUndef %v2int
       |%v2intConst = OpConstantComposite %v2int %zero %zero
       |%v2floatConst = OpConstantComposite %v2float %fval %fval
       |%four = OpConstant %int 4
       |%arr4v2int = OpTypeArray %v2int %four
       |%offsetsConst = OpConstantComposite %arr4v2int %v2intConst %v2intConst %v2intConst %v2intConst
       |%imgCube = OpTypeImage %float Cube 0 0 0 1 Unknown
       |%imgCubeVal = OpUndef %imgCube
       |%imgSubpass = OpTypeImage %float SubpassData 0 0 0 2 Unknown
       |%imgSubpassVal = OpUndef %imgSubpass
       |%sparseStruct = OpTypeStruct %int %v4float
       |%sparseScalarStruct = OpTypeStruct %int %float
       |%sparseAnyStruct = OpTypeStruct %int %v4int
       |%sparseFloatStruct = OpTypeStruct %float %v4float
       |%sparseIntStruct = OpTypeStruct %int %int
       |%sparseBoolStruct = OpTypeStruct %int %bool
       |%sparseFloatScalarStruct = OpTypeStruct %float %float
       |%sparseVal = OpUndef %sparseStruct
       |%sparseScalarVal = OpUndef %sparseScalarStruct
       |%sparseAnyVal = OpUndef %sparseAnyStruct
       |%sparseFloatVal = OpUndef %sparseFloatStruct
       |%sparseIntVal = OpUndef %sparseIntStruct
       |%sparseBoolVal = OpUndef %sparseBoolStruct
       |%sparseFloatScalarVal = OpUndef %sparseFloatScalarStruct
       |%v3intVal = OpUndef %v3int
       |%v4intVal = OpUndef %v4int
       |%v2floatVal = OpUndef %v2float
       |%v2doubleVal = OpUndef %v2double
       |%v2halfVal = OpUndef %v2half
       |%v3floatVal = OpUndef %v3float
       |%v4floatVal = OpUndef %v4float
       |%longVal = OpUndef %long
       |%doubleVal = OpUndef %double
       |""".stripMargin

  private val imageBufferHead =
    s"; Version: 1.5\n$imageBase%siBuffer = OpTypeSampledImage %imgBuffer\n%siBufferVal = OpUndef %siBuffer\n"

  private val openCLSampledImageBase =
    """%void = OpTypeVoid
      |%sampler = OpTypeSampler
      |%samplerVal = OpUndef %sampler
      |%voidImg = OpTypeImage %void 2D 0 0 0 0 Unknown
      |%voidImgDepth = OpTypeImage %void 2D 1 0 0 0 Unknown
      |%voidImgVal = OpUndef %voidImg
      |%siOCL = OpTypeSampledImage %voidImg
      |%siOCLDepth = OpTypeSampledImage %voidImgDepth
      |""".stripMargin

  private val extendedHead =
    s"""%glsl = OpExtInstImport "GLSL.std.450"
       |$imageBase%main = OpFunction %void None %fn
       |%entry = OpLabel
       |""".stripMargin

  private val extendedTail       = "\nOpReturn\nOpFunctionEnd\n"
  private val openCLCapabilities =
    """OpCapability Addresses
      |OpCapability Kernel
      |OpCapability Int8
      |OpCapability Int16
      |OpCapability Int64
      |OpCapability Float64
      |OpCapability AtomicFloat32MinMaxEXT
      |OpCapability AtomicFloat32AddEXT
      |OpExtension "SPV_EXT_shader_atomic_float_min_max"
      |OpExtension "SPV_EXT_shader_atomic_float_add"
      |""".stripMargin
  private val openCLPrelude =
    s"""${openCLCapabilities}OpMemoryModel Physical64 OpenCL
       |OpEntryPoint Kernel %main "main"
       |""".stripMargin
  private val openCLTypes: String =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%short = OpTypeInt 16 0
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%ptr = OpTypePointer Function %int
      |%fptr = OpTypePointer Function %float
      |%ucptr = OpTypePointer UniformConstant %int
      |%fn = OpTypeFunction %void
      |""".stripMargin
  private val openCLConstants: String =
    """%one = OpConstant %int 1
      |%shortVal = OpConstant %short 1
      |%fval = OpConstant %float 1.0
      |%yes = OpConstantTrue %bool
      |%scope = OpConstant %int 2
      |%sem = OpConstant %int 0
      |%lone = OpConstant %long 1
      |""".stripMargin
  private val openCLFunction: String =
    "%main = OpFunction %void None %fn\n%entry = OpLabel\nOpReturn\nOpFunctionEnd\n"
  private val openCLVariableHead: String =
    s"$openCLPrelude$openCLTypes$openCLConstants%main = OpFunction %void None %fn\n%entry = OpLabel\n" +
      "%var = OpVariable %ptr Function\n%fvar = OpVariable %fptr Function\n%ucval = OpUndef %ucptr\n"

  private case class Atomic(opcode: String, operands: Vector[String], result: Boolean, value: Option[Int]) {
    def pointer: Int = if (result) 2 else 0
  }

  private val atomics: Vector[Atomic] = Vector(
    Atomic("OpAtomicLoad", Vector("%int", "%v", "%var", "%scope", "%sem"), result = true, None),
    Atomic("OpAtomicStore", Vector("%var", "%scope", "%sem", "%one"), result = false, Some(3)),
    Atomic("OpAtomicExchange", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic(
      "OpAtomicCompareExchange",
      Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
      result = true,
      Some(6)
    ),
    Atomic(
      "OpAtomicCompareExchangeWeak",
      Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
      result = true,
      Some(6)
    ),
    Atomic("OpAtomicIIncrement", Vector("%int", "%v", "%var", "%scope", "%sem"), result = true, None),
    Atomic("OpAtomicIDecrement", Vector("%int", "%v", "%var", "%scope", "%sem"), result = true, None),
    Atomic("OpAtomicIAdd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicISub", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicSMin", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicUMin", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicSMax", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicUMax", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicAnd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicOr", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicXor", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), result = true, Some(5)),
    Atomic("OpAtomicFlagTestAndSet", Vector("%bool", "%v", "%var", "%scope", "%sem"), result = true, None),
    Atomic("OpAtomicFlagClear", Vector("%var", "%scope", "%sem"), result = false, None),
    Atomic("OpAtomicFMinEXT", Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"), result = true, None),
    Atomic("OpAtomicFMaxEXT", Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"), result = true, None),
    Atomic("OpAtomicFAddEXT", Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"), result = true, None)
  )

  private def comparatorRules(opcode: String): Vector[String] =
    if (opcode == "OpAtomicCompareExchange" || opcode == "OpAtomicCompareExchangeWeak")
      Vector(s"$opcode.Comparator")
    else Vector.empty

  private val integerAtomics: Set[String] = Set(
    "OpAtomicLoad",
    "OpAtomicStore",
    "OpAtomicExchange",
    "OpAtomicCompareExchange",
    "OpAtomicCompareExchangeWeak",
    "OpAtomicIIncrement",
    "OpAtomicIDecrement",
    "OpAtomicIAdd",
    "OpAtomicISub",
    "OpAtomicSMin",
    "OpAtomicUMin",
    "OpAtomicSMax",
    "OpAtomicUMax",
    "OpAtomicAnd",
    "OpAtomicOr",
    "OpAtomicXor"
  )

  private val atomicWitnesses: Map[String, Witness] = atomics.map { atomic =>
    s"${atomic.opcode}.opencl" -> Witness(openCLVariableHead, atomic.opcode, atomic.operands, functionTail)
  }.toMap

  private val openCLInt64VariableHead: String =
    openCLVariableHead.replace("OpCapability Int64\n", "OpCapability Int64\nOpCapability Int64Atomics\n")

  private val atomicExtraWitnesses: Map[String, Witness] =
    atomics.map { atomic =>
      s"${atomic.opcode}.int64opencl" ->
        Witness(openCLInt64VariableHead, atomic.opcode, atomic.operands, functionTail)
    }.toMap ++ Map(
      "OpAtomicLoad.float" ->
        Witness(openCLVariableHead, "OpAtomicLoad", Vector("%float", "%v", "%fvar", "%scope", "%sem"), functionTail),
      "OpAtomicStore.float" ->
        Witness(openCLVariableHead, "OpAtomicStore", Vector("%fvar", "%scope", "%sem", "%fval"), functionTail),
      "OpAtomicExchange.float" -> Witness(
        openCLVariableHead,
        "OpAtomicExchange",
        Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      )
    )

  private val atomicComparatorCases: Vector[Case] = Vector(
    Case(
      "OpAtomicCompareExchange",
      Vector(7 -> "%fval"),
      Vector("OpAtomicCompareExchange.Comparator"),
      witness = "OpAtomicCompareExchange.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpAtomicCompareExchangeWeak",
      Vector(7 -> "%fval"),
      Vector("OpAtomicCompareExchangeWeak.Comparator"),
      witness = "OpAtomicCompareExchangeWeak.opencl",
      environment = Validation.Environment.OpenCLCompute
    )
  )

  private val atomicExtraCases: Vector[Case] = {
    val int64 = atomics.flatMap { atomic =>
      val integer = integerAtomics(atomic.opcode)
      val witness = s"${atomic.opcode}.int64opencl"
      val result  =
        if (integer && atomic.result)
          Vector(
            Case(
              atomic.opcode,
              Vector(0 -> "%short"),
              Vector(s"${atomic.opcode}.IdResultType.OpenCL.Int64") ++ comparatorRules(atomic.opcode),
              witness = witness,
              environment = Validation.Environment.OpenCLCompute
            )
          )
        else Vector.empty
      val value =
        if (integer) atomic.value.map(index =>
          Case(
            atomic.opcode,
            Vector(index -> "%shortVal"),
            Vector(s"${atomic.opcode}.Value.OpenCL.Int64"),
            witness = witness,
            environment = Validation.Environment.OpenCLCompute
          )
        ).toVector
        else Vector.empty
      result ++ value
    }
    int64 ++ Vector(
      Case(
        "OpAtomicIAdd",
        Vector.empty,
        Vector.empty,
        witness = "OpAtomicIAdd.int64opencl",
        environment = Validation.Environment.OpenCLCompute
      ),
      Case(
        "OpAtomicIAdd",
        Vector(0 -> "%long"),
        Vector.empty,
        witness = "OpAtomicIAdd.int64opencl",
        environment = Validation.Environment.OpenCLCompute
      ),
      Case(
        "OpAtomicIAdd",
        Vector(5 -> "%lone"),
        Vector.empty,
        witness = "OpAtomicIAdd.int64opencl",
        environment = Validation.Environment.OpenCLCompute
      ),
      Case(
        "OpAtomicLoad",
        Vector.empty,
        Vector.empty,
        witness = "OpAtomicLoad.float",
        environment = Validation.Environment.OpenCLCompute
      ),
      Case(
        "OpAtomicStore",
        Vector.empty,
        Vector.empty,
        witness = "OpAtomicStore.float",
        environment = Validation.Environment.OpenCLCompute
      ),
      Case(
        "OpAtomicExchange",
        Vector.empty,
        Vector.empty,
        witness = "OpAtomicExchange.float",
        environment = Validation.Environment.OpenCLCompute
      )
    )
  }

  private val atomicCases: Vector[Case] = atomics.flatMap { atomic =>
    val integer = integerAtomics(atomic.opcode)
    val result  =
      if (integer && atomic.result)
        Vector(
          Case(
            atomic.opcode,
            Vector(0 -> "%long"),
            Vector(s"${atomic.opcode}.IdResultType.OpenCL") ++ comparatorRules(atomic.opcode),
            witness = s"${atomic.opcode}.opencl",
            environment = Validation.Environment.OpenCLCompute
          )
        )
      else Vector.empty
    val value =
      if (integer) atomic.value.map(index =>
        Case(
          atomic.opcode,
          Vector(index -> "%lone"),
          Vector(s"${atomic.opcode}.Value.OpenCL"),
          witness = s"${atomic.opcode}.opencl",
          environment = Validation.Environment.OpenCLCompute
        )
      ).toVector
      else Vector.empty
    result ++ value ++ Vector(
      Case(
        atomic.opcode,
        Vector(atomic.pointer -> "%ucval"),
        Vector(s"${atomic.opcode}.Pointer.OpenCL", s"${atomic.opcode}.Pointer.storage") ++
          (if (Set("OpAtomicFAddEXT", "OpAtomicFMinEXT", "OpAtomicFMaxEXT")(atomic.opcode))
             Vector(s"${atomic.opcode}.Pointer")
           else Vector.empty),
        witness = s"${atomic.opcode}.opencl",
        environment = Validation.Environment.OpenCLCompute
      )
    )
  }

  private val openCLCases: Vector[Case] = Vector(
    Case(
      "OpEntryPoint",
      Vector(0 -> "GLCompute"),
      Vector("OpEntryPoint.ExecutionModel.OpenCL"),
      witness = "OpEntryPoint.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeInt",
      Vector(1 -> "24"),
      Vector("OpTypeInt.Width.OpenCL"),
      witness = "OpTypeInt.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeInt",
      Vector(2 -> "1"),
      Vector("OpTypeInt.Signedness.OpenCL"),
      witness = "OpTypeInt.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeFloat",
      Vector(1 -> "8"),
      Vector("OpTypeFloat.Width.OpenCL"),
      witness = "OpTypeFloat.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeImage",
      Vector(1 -> "%float"),
      Vector("OpTypeImage.SampledType.OpenCL"),
      witness = "OpTypeImage.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeImage",
      Vector(5 -> "1"),
      Vector("OpTypeImage.MS.OpenCL"),
      witness = "OpTypeImage.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeImage",
      Vector(6 -> "1"),
      Vector("OpTypeImage.Sampled.OpenCL"),
      witness = "OpTypeImage.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpTypeImage",
      Vector(7 -> "Rgba32f"),
      Vector("OpTypeImage.ImageFormat.OpenCL"),
      witness = "OpTypeImage.opencl",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpEntryPoint",
      Vector.empty,
      Vector.empty,
      witness = "OpEntryPoint.recursion",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpEntryPoint",
      Vector(1 -> "%direct"),
      Vector("OpEntryPoint.EntryPoint.OpenCL"),
      witness = "OpEntryPoint.recursion",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpEntryPoint",
      Vector(1 -> "%mutualA"),
      Vector("OpEntryPoint.EntryPoint.OpenCL"),
      witness = "OpEntryPoint.recursion",
      environment = Validation.Environment.OpenCLCompute
    ),
    Case(
      "OpEntryPoint",
      Vector(1 -> "%undefinedEntry"),
      Vector.empty,
      witness = "OpEntryPoint.opencl",
      environment = Validation.Environment.OpenCLCompute
    )
  )

  private val openCLWitnesses: Map[String, Witness] = Map(
    "OpTypeInt.opencl" -> Witness(
      s"$openCLPrelude$openCLTypes",
      "OpTypeInt",
      Vector("%i", "8", "0"),
      s"\n$openCLConstants$openCLFunction"
    ),
    "OpTypeFloat.opencl" -> Witness(
      s"$openCLPrelude$openCLTypes",
      "OpTypeFloat",
      Vector("%f2", "64"),
      s"\n$openCLConstants$openCLFunction"
    ),
    "OpTypeImage.opencl" ->
      Witness(
        s"$openCLPrelude$openCLTypes",
        "OpTypeImage",
        Vector("%img", "%void", "2D", "0", "0", "0", "0", "Unknown", "ReadOnly"),
        s"\n$openCLConstants$openCLFunction"
      ),
    "OpEntryPoint.opencl" -> Witness(
      s"${openCLCapabilities}OpMemoryModel Physical64 OpenCL\n",
      "OpEntryPoint",
      Vector("Kernel", "%main", "\"main\""),
      s"\n$openCLTypes$openCLConstants$openCLFunction"
    ),
    "OpEntryPoint.recursion" -> Witness(
      s"${openCLCapabilities}OpMemoryModel Physical64 OpenCL\n",
      "OpEntryPoint",
      Vector("Kernel", "%main", "\"main\""),
      s"\n$openCLTypes$openCLConstants" + """|%main = OpFunction %void None %fn
         |%mainEntry = OpLabel
         |%call1 = OpFunctionCall %void %shared
         |%call2 = OpFunctionCall %void %other
         |OpReturn
         |OpFunctionEnd
         |%other = OpFunction %void None %fn
         |%otherEntry = OpLabel
         |%call3 = OpFunctionCall %void %shared
         |OpReturn
         |OpFunctionEnd
         |%shared = OpFunction %void None %fn
         |%sharedEntry = OpLabel
         |OpReturn
         |OpFunctionEnd
         |%direct = OpFunction %void None %fn
         |%directEntry = OpLabel
         |%call4 = OpFunctionCall %void %direct
         |OpReturn
         |OpFunctionEnd
         |%mutualA = OpFunction %void None %fn
         |%mutualAEntry = OpLabel
         |%call5 = OpFunctionCall %void %mutualB
         |OpReturn
         |OpFunctionEnd
         |%mutualB = OpFunction %void None %fn
         |%mutualBEntry = OpLabel
         |%call6 = OpFunctionCall %void %mutualA
         |OpReturn
         |OpFunctionEnd
         |""".stripMargin
    )
  )

  private val imageFunctionHead = s"$imageBase%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val maskedHead        =
    "OpCapability MaskedGatherScatterINTEL\n" + s"$l2Head%ptrvec4 = OpTypeVector %ptr 4\n%bvec2 = OpTypeVector %bool 2\n" +
      "%ivecVal = OpUndef %ivec4\n%ptrvecVal = OpUndef %ptrvec4\n%maskVal = OpUndef %bvec4\n%mask2Val = OpUndef %bvec2\n"
  private val namedBarrierHead = s"$functionHead%nb = OpTypeNamedBarrier\n%nbVal = OpUndef %nb\n"
  private val samplerHead      = s"$base%sampler = OpTypeSampler\n"

  private def atomicVectorHead(capability: Boolean): String =
    (if (capability) "OpCapability AtomicFloat16VectorNV\n" else "") +
      s"""$base%half = OpTypeFloat 16
         |%v2half = OpTypeVector %half 2
         |%v3half = OpTypeVector %half 3
         |%v4half = OpTypeVector %half 4
         |%p2half = OpTypePointer Function %v2half
         |%p3half = OpTypePointer Function %v3half
         |%p4half = OpTypePointer Function %v4half
         |%p2float = OpTypePointer Function %vec2f
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |%fvar = OpVariable %fptr Function
         |%var2half = OpVariable %p2half Function
         |%var3half = OpVariable %p3half Function
         |%var4half = OpVariable %p4half Function
         |%var2float = OpVariable %p2float Function
         |%val2half = OpUndef %v2half
         |%val3half = OpUndef %v3half
         |%val4half = OpUndef %v4half
         |%val2float = OpUndef %vec2f
         |""".stripMargin

  private val coopTypes =
    s"""$base%two = OpConstant %int 2
       |%matA = OpTypeCooperativeMatrixKHR %float %subgroup %one %one %zero
       |%matB = OpTypeCooperativeMatrixKHR %float %subgroup %one %one %one
       |%matC = OpTypeCooperativeMatrixKHR %float %subgroup %one %one %two
       |%matNVA = OpTypeCooperativeMatrixNV %float %subgroup %one %one
       |%matNVC = OpTypeCooperativeMatrixNV %float %subgroup %one %one
       |%colMajor = OpConstantTrue %bool
       |%tlayout = OpTypeTensorLayoutNV %one %zero
       |%layout = OpConstant %int 0
       |%stride = OpConstant %int 1
       |""".stripMargin
  private val coopHead =
    s"""$coopTypes%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |%matAVal = OpUndef %matA
       |%matBVal = OpUndef %matB
       |%matCVal = OpUndef %matC
       |%matNVAVal = OpUndef %matNVA
       |%matNVCVal = OpUndef %matNVC
       |%tlayoutVal = OpUndef %tlayout
       |%nonconst = OpIAdd %int %one %one
       |""".stripMargin

  private val cvecHead =
    s"""$base%cvec = OpTypeVectorIdEXT %float %one
       |OpDecorate %arr ArrayStride 4
       |%arr = OpTypeArray %float %one
       |%parr = OpTypePointer StorageBuffer %arr
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%parrVar = OpVariable %parr StorageBuffer
       |%cvecVal = OpUndef %cvec
       |%nonconst = OpIAdd %int %one %one
       |""".stripMargin

  private val armTypes =
    s"""${base}OpDecorate %arr ArrayStride 4
       |%arr = OpTypeArray %int %one
       |%arrVal = OpConstantComposite %arr %one
       |%tensor = OpTypeTensorARM %float %one %arrVal
       |%nonconst = OpIAdd %int %one %one
       |""".stripMargin
  private val armHead =
    s"""$armTypes%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%tensorVal = OpUndef %tensor
       |%coordVal = OpUndef %arr
       |""".stripMargin
  private val blockHead =
    s"""$functionHead%cptrVal = OpUndef %cptr
       |%vivec2Val = OpUndef %vivec2
       |%elemVal = OpUndef %elem
       |%ptrVal = OpUndef %ptr
       |%fptrVal = OpUndef %fptr
       |""".stripMargin
  private val bindlessHead         = s"$imageBase%floatPtrVal = OpUndef %fptr\n"
  private val variantHead          = s"$functionHead%specTrue = OpSpecConstantTrue %bool\n"
  private val tensorAddressingHead =
    s"""$base%nonconst = OpIAdd %int %one %one
       |%tlayout = OpTypeTensorLayoutNV %one %zero
       |%tview = OpTypeTensorViewNV %one %yes %zero
       |%tlayoutVal = OpUndef %tlayout
       |%tviewVal = OpUndef %tview
       |""".stripMargin
  private val qcomHead =
    s"""$base%two = OpConstant %int 2
       |%arr1 = OpTypeArray %float %one
       |%arr2 = OpTypeArray %float %two
       |%arrInt = OpTypeArray %int %one
       |%matQA = OpTypeCooperativeMatrixKHR %float %subgroup %two %one %zero
       |%matQB = OpTypeCooperativeMatrixKHR %float %subgroup %one %two %one
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%arr1Val = OpUndef %arr1
       |%arr2Val = OpUndef %arr2
       |%arrIntVal = OpUndef %arrInt
       |%matQAVal = OpUndef %matQA
       |""".stripMargin
  private val tensorHead =
    s"""$base%tlayout = OpTypeTensorLayoutNV %one %zero
       |%tview = OpTypeTensorViewNV %one %yes %zero
       |OpDecorate %sbarr ArrayStride 4
       |%sbarr = OpTypeArray %float %one
       |%sbptr = OpTypePointer StorageBuffer %sbarr
       |%matC = OpTypeCooperativeMatrixKHR %float %subgroup %one %one %zero
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%sbvar = OpVariable %sbptr StorageBuffer
       |%tlayoutVal = OpUndef %tlayout
       |%tviewVal = OpUndef %tview
       |%matCVal = OpUndef %matC
       |""".stripMargin
  private val perElementHead =
    s"""$coopTypes%fnPer = OpTypeFunction %void %int %int %float %float
       |%perFunc = OpFunction %void None %fnPer
       |%p0 = OpFunctionParameter %int
       |%p1 = OpFunctionParameter %int
       |%p2 = OpFunctionParameter %float
       |%p3 = OpFunctionParameter %float
       |%perEntry = OpLabel
       |OpReturn
       |OpFunctionEnd
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%matCVal = OpUndef %matC
       |""".stripMargin
  private val funcPtrHead =
    s"""$base%fnInt = OpTypeFunction %void %int
       |%codeptr = OpTypePointer CodeSectionINTEL %fnInt
       |%callee = OpFunction %void None %fnInt
       |%param = OpFunctionParameter %int
       |%calleeEntry = OpLabel
       |OpReturn
       |OpFunctionEnd
       |%fp = OpConstantFunctionPointerINTEL %codeptr %callee
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |""".stripMargin
  private val continuedHead =
    s"""$base%specArr = OpTypeArray %int %specValue
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%cc = OpCompositeConstruct %specArr %one
       |""".stripMargin
  private val aliasScopeHead =
    s"""$base%aliasDomain = OpAliasDomainDeclINTEL
       |%aliasScope = OpAliasScopeDeclINTEL %aliasDomain
       |%scopeList = OpAliasScopeListDeclINTEL %aliasScope
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%cptrVal = OpUndef %cptr
       |""".stripMargin
  private val variantCopyHead    = s"$variantHead%specFalse = OpSpecConstantFalse %bool\n"
  private val sparseResidentHead =
    s"$imageBase%sparseRead = OpImageSparseRead %sparseAnyStruct %imgStorageVal %v2intVal\n" +
      "%code = OpCompositeExtract %int %sparseRead 0\n%badCode = OpCompositeExtract %int %sparseIntVal 0\n"

  private lazy val witnesses: Map[String, Witness] = Map(
    "OpTypeVector"   -> Witness(base, "OpTypeVector", Vector("%v", "%float", "4"), ""),
    "OpTypeMatrix"   -> Witness(s"$base$vector", "OpTypeMatrix", Vector("%m", "%vec4", "3"), ""),
    "OpTypeInt"      -> Witness(base, "OpTypeInt", Vector("%i", "32", "0"), ""),
    "OpTypeFloat"    -> Witness(base, "OpTypeFloat", Vector("%f", "32"), ""),
    "OpTypePointer"  -> Witness(base, "OpTypePointer", Vector("%p", "Function", "%int"), ""),
    "OpTypeArray"    -> Witness(base, "OpTypeArray", Vector("%a", "%int", "%one"), ""),
    "OpTypeFunction" -> Witness(base, "OpTypeFunction", Vector("%fn2", "%void"), ""),
    "OpTypeImage"    -> Witness(
      base,
      "OpTypeImage",
      Vector("%img", "%float", "2D", "0", "0", "0", "1", "Unknown"),
      ""
    ),
    "OpFunction" ->
      Witness(
        base,
        "OpFunction",
        Vector("%void", "%main", "None", "%fn"),
        "\n%entry = OpLabel\nOpReturn\nOpFunctionEnd\n"
      ),
    "OpFunctionCall"      -> Witness(functionHead, "OpFunctionCall", Vector("%void", "%call", "%main"), functionTail),
    "OpBranch"            -> Witness(functionHead, "OpBranch", Vector("%entry"), functionTail),
    "OpBranchConditional" ->
      Witness(functionHead, "OpBranchConditional", Vector("%yes", "%entry", "%entry"), functionTail),
    "OpSwitch"          -> Witness(functionHead, "OpSwitch", Vector("%one", "%entry"), functionTail),
    "OpSelectionMerge"  -> Witness(functionHead, "OpSelectionMerge", Vector("%entry", "None"), functionTail),
    "OpLoopMerge"       -> Witness(functionHead, "OpLoopMerge", Vector("%entry", "%entry", "None"), functionTail),
    "OpLoad"            -> Witness(memoryHead, "OpLoad", Vector("%int", "%v", "%var", "None"), functionTail),
    "OpStore"           -> Witness(memoryHead, "OpStore", Vector("%var", "%one", "None"), functionTail),
    "OpCopyMemory"      -> Witness(memoryHead, "OpCopyMemory", Vector("%var", "%var"), functionTail),
    "OpCopyMemorySized" ->
      Witness(memoryHead, "OpCopyMemorySized", Vector("%var", "%var", "%one"), functionTail),
    "OpVariable"    -> Witness(functionHead, "OpVariable", Vector("%ptr", "%var", "Function", "%one"), functionTail),
    "OpAccessChain" ->
      Witness(structHead, "OpAccessChain", Vector("%elem", "%ac", "%svar", "%zero"), functionTail),
    "OpInBoundsAccessChain" ->
      Witness(structHead, "OpInBoundsAccessChain", Vector("%elem", "%ac", "%svar", "%zero"), functionTail),
    "OpPtrAccessChain" ->
      Witness(structHead, "OpPtrAccessChain", Vector("%elem", "%ac", "%svar", "%one", "%zero"), functionTail),
    "OpInBoundsPtrAccessChain" ->
      Witness(structHead, "OpInBoundsPtrAccessChain", Vector("%elem", "%ac", "%svar", "%one", "%zero"), functionTail),
    "OpInBoundsPtrAccessChain.masked" ->
      Witness(
        maskedHead,
        "OpInBoundsPtrAccessChain",
        Vector("%elem", "%ac2", "%ptrvecVal", "%one", "%zero"),
        functionTail
      ),
    "OpCompositeConstruct" ->
      Witness(functionHead, "OpCompositeConstruct", Vector("%struct", "%cc", "%one", "%fval"), functionTail),
    "OpCompositeExtract" ->
      Witness(compositeHead, "OpCompositeExtract", Vector("%int", "%ex", "%sv", "0"), functionTail),
    "OpCompositeInsert" ->
      Witness(compositeHead, "OpCompositeInsert", Vector("%struct", "%ins", "%one", "%sv", "0"), functionTail),
    "OpVectorShuffle" ->
      Witness(shuffleHead, "OpVectorShuffle", Vector("%vec4", "%sh", "%v4a", "%v4a", "0 1 2 3"), functionTail),
    "OpUntypedVariableKHR" ->
      Witness(functionHead, "OpUntypedVariableKHR", Vector("%uptr", "%uvar", "Function", "%struct"), functionTail),
    "OpUntypedAccessChainKHR" ->
      Witness(
        untypedHead,
        "OpUntypedAccessChainKHR",
        Vector("%uptr", "%uac", "%struct", "%uvar", "%zero"),
        functionTail
      ),
    "OpUntypedInBoundsAccessChainKHR" ->
      Witness(
        untypedHead,
        "OpUntypedInBoundsAccessChainKHR",
        Vector("%uptr", "%uac", "%struct", "%uvar", "%zero"),
        functionTail
      ),
    "OpUntypedPtrAccessChainKHR" ->
      Witness(
        untypedHead,
        "OpUntypedPtrAccessChainKHR",
        Vector("%uptr", "%uac", "%struct", "%uvar", "%one", "%zero"),
        functionTail
      ),
    "OpUntypedInBoundsPtrAccessChainKHR" ->
      Witness(
        untypedHead,
        "OpUntypedInBoundsPtrAccessChainKHR",
        Vector("%uptr", "%uac", "%struct", "%uvar", "%one", "%zero"),
        functionTail
      ),
    "OpUntypedPrefetchKHR" ->
      Witness(functionHead, "OpUntypedPrefetchKHR", Vector("%cptr", "%one"), functionTail),
    "OpUntypedArrayLengthKHR" ->
      Witness(untypedHead, "OpUntypedArrayLengthKHR", Vector("%int", "%len", "%rtstruct", "%uvar", "1"), functionTail),
    "OpAtomicLoad" ->
      Witness(variableHead, "OpAtomicLoad", Vector("%int", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicStore" ->
      Witness(variableHead, "OpAtomicStore", Vector("%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicExchange" ->
      Witness(variableHead, "OpAtomicExchange", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicIAdd" ->
      Witness(variableHead, "OpAtomicIAdd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicCompareExchange" ->
      Witness(
        variableHead,
        "OpAtomicCompareExchange",
        Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
        functionTail
      ),
    "OpVectorExtractDynamic" ->
      Witness(vectorVariableHead, "OpVectorExtractDynamic", Vector("%float", "%v", "%vu", "%one"), functionTail),
    "OpCopyObject"          -> Witness(functionHead, "OpCopyObject", Vector("%int", "%copy", "%one"), functionTail),
    "OpCopyLogical"         -> Witness(logicalHead, "OpCopyLogical", Vector("%logicalB", "%cl", "%sv"), functionTail),
    "OpVectorInsertDynamic" ->
      Witness(l2Head, "OpVectorInsertDynamic", Vector("%vec4", "%vi", "%vec", "%fval", "%one"), functionTail),
    "OpCompositeConstructVector" ->
      Witness(l2Head, "OpCompositeConstruct", Vector("%vec4", "%ccv", "%vec2f", "%vec2f"), functionTail),
    "OpCompositeConstructCount" ->
      Witness(struct3Head, "OpCompositeConstruct", Vector("%struct", "%ccc", "%one", "%fval"), functionTail),
    "OpCopyMemoryMasks" ->
      Witness(
        memoryHead,
        "OpCopyMemory",
        Vector(
          "%var",
          "%var",
          "MakePointerAvailable|NonPrivatePointer %scope",
          "MakePointerVisible|NonPrivatePointer %scope"
        ),
        functionTail
      ),
    "OpCopyMemorySizedMasks" ->
      Witness(
        memoryHead,
        "OpCopyMemorySized",
        Vector(
          "%var",
          "%var",
          "%one",
          "MakePointerAvailable|NonPrivatePointer %scope",
          "MakePointerVisible|NonPrivatePointer %scope"
        ),
        functionTail
      ),
    "OpVariableUndefInitializer" ->
      Witness(undefIntHead, "OpVariable", Vector("%ptr", "%var", "Function", "%one"), functionTail),
    "OpUntypedVariableInit" ->
      Witness(
        untypedInitHead,
        "OpUntypedVariableKHR",
        Vector("%uptr", "%uv", "Function", "%struct", "%structNull"),
        functionTail
      ),
    "OpUntypedVariableNoType" ->
      Witness(untypedNoTypeHead, "OpUntypedVariableKHR", Vector("%uuni", "%uv", "Uniform"), functionTail),
    "OpUntypedPrefetchFull" ->
      Witness(prefetchHead, "OpUntypedPrefetchKHR", Vector("%cptr", "%one", "%one", "%one", "%one"), functionTail),
    "OpPtrEqual"    -> Witness(memoryHead, "OpPtrEqual", Vector("%bool", "%pe", "%var", "%var"), functionTail),
    "OpPtrNotEqual" ->
      Witness(memoryHead, "OpPtrNotEqual", Vector("%bool", "%pne", "%var", "%var"), functionTail),
    "OpConstantComposite" ->
      Witness(base, "OpConstantComposite", Vector("%struct", "%cc", "%one", "%fval"), ""),
    "OpSpecConstantComposite" ->
      Witness(base, "OpSpecConstantComposite", Vector("%struct", "%scc", "%one", "%fval"), ""),
    "OpConstantCompositeCount" ->
      Witness(struct3Base, "OpConstantComposite", Vector("%struct", "%ccc", "%one", "%fval"), ""),
    "OpSpecConstantCompositeCount" ->
      Witness(struct3Base, "OpSpecConstantComposite", Vector("%struct", "%sccc", "%one", "%fval"), ""),
    "OpConstantCompositeClass" ->
      Witness(parameterBase, "OpConstantComposite", Vector("%struct", "%ccp", "%one", "%fval"), ""),
    "OpSpecConstantCompositeClass" ->
      Witness(parameterBase, "OpSpecConstantComposite", Vector("%struct", "%scp", "%one", "%fval"), ""),
    "OpPhi"          -> Witness(functionHead, "OpPhi", Vector("%int", "%p", "%one", "%entry"), functionTail),
    "OpSwitchTarget" ->
      Witness(functionHead, "OpSwitch", Vector("%one", "%entry", "0 %entry"), functionTail),
    "OpReturnValue"          -> Witness(returnHead, "OpReturnValue", Vector("%one"), "\nOpFunctionEnd\n"),
    "OpFunctionCallArgument" ->
      Witness(callHead, "OpFunctionCall", Vector("%void", "%call", "%main", "%one"), functionTail),
    "OpConstantCompositeArray" ->
      Witness(constantCompositeHead, "OpConstantComposite", Vector("%arr2", "%ac", "%one", "%one"), ""),
    "OpConstantCompositeMatrix" ->
      Witness(constantCompositeHead, "OpConstantComposite", Vector("%mat2", "%mc", "%v2c", "%v2c"), ""),
    "OpConstantCompositeStruct" ->
      Witness(constantCompositeHead, "OpConstantComposite", Vector("%struct", "%sc", "%one", "%fval"), ""),
    "OpConstantCompositeVector" ->
      Witness(constantCompositeHead, "OpConstantComposite", Vector("%vec2f", "%vc", "%fval", "%fval"), ""),
    "OpConstantCompositeArraySpec" ->
      Witness(arraySpecHead, "OpConstantComposite", Vector("%arrSpec", "%acs", "%one", "%one"), ""),
    "OpVariableParameter" ->
      Witness(parameterBase, "OpVariable", Vector("%ptr", "%var", "Function", "%one"), ""),
    "OpGroupAll"       -> Witness(functionHead, "OpGroupAll", Vector("%bool", "%g", "%scope", "%yes"), functionTail),
    "OpIAdd"           -> Witness(functionHead, "OpIAdd", Vector("%int", "%sum", "%one", "%one"), functionTail),
    "OpControlBarrier" ->
      Witness(functionHead, "OpControlBarrier", Vector("%scope", "%scope", "%sem"), functionTail),
    "OpMemoryBarrier"     -> Witness(vulkanFunctionHead, "OpMemoryBarrier", Vector("%scope", "%sem"), functionTail),
    "OpSNegate"           -> Witness(l2Head, "OpSNegate", Vector("%int", "%neg", "%one"), functionTail),
    "OpFNegate"           -> Witness(l2Head, "OpFNegate", Vector("%float", "%neg", "%fval"), functionTail),
    "OpISub"              -> Witness(l2Head, "OpISub", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpIMul"              -> Witness(l2Head, "OpIMul", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSDiv"              -> Witness(l2Head, "OpSDiv", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSRem"              -> Witness(l2Head, "OpSRem", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSMod"              -> Witness(l2Head, "OpSMod", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpUDiv"              -> Witness(l2Head, "OpUDiv", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpUMod"              -> Witness(l2Head, "OpUMod", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpFAdd"              -> Witness(l2Head, "OpFAdd", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFSub"              -> Witness(l2Head, "OpFSub", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFMul"              -> Witness(l2Head, "OpFMul", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFDiv"              -> Witness(l2Head, "OpFDiv", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFRem"              -> Witness(l2Head, "OpFRem", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpFMod"              -> Witness(l2Head, "OpFMod", Vector("%float", "%r", "%fval", "%fval"), functionTail),
    "OpVectorTimesScalar" ->
      Witness(l2Head, "OpVectorTimesScalar", Vector("%vec4", "%r", "%vec", "%fval"), functionTail),
    "OpMatrixTimesScalar" ->
      Witness(l2Head, "OpMatrixTimesScalar", Vector("%mat4", "%r", "%mat", "%fval"), functionTail),
    "OpVectorTimesMatrix" ->
      Witness(l2Head, "OpVectorTimesMatrix", Vector("%vec4", "%r", "%vec", "%mat"), functionTail),
    "OpMatrixTimesVector" ->
      Witness(l2Head, "OpMatrixTimesVector", Vector("%vec4", "%r", "%mat", "%vec"), functionTail),
    "OpMatrixTimesMatrix" ->
      Witness(l2Head, "OpMatrixTimesMatrix", Vector("%mat4", "%r", "%mat", "%mat"), functionTail),
    "OpOuterProduct" -> Witness(l2Head, "OpOuterProduct", Vector("%mat4", "%r", "%vec", "%vec"), functionTail),
    "OpDot"          -> Witness(l2Head, "OpDot", Vector("%float", "%r", "%vec", "%vec"), functionTail),
    "OpIAddCarry"    -> Witness(l2Head, "OpIAddCarry", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpISubBorrow"   -> Witness(l2Head, "OpISubBorrow", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpUMulExtended" -> Witness(l2Head, "OpUMulExtended", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpSMulExtended" -> Witness(l2Head, "OpSMulExtended", Vector("%struct2", "%r", "%one", "%one"), functionTail),
    "OpSDot"         -> Witness(l2Head, "OpSDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpSDotPacked"   ->
      Witness(l2Head, "OpSDot", Vector("%char", "%r", "%one", "%one", "PackedVectorFormat4x8Bit"), functionTail),
    "OpUDot"       -> Witness(l2Head, "OpUDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpSUDot"      -> Witness(l2Head, "OpSUDot", Vector("%int", "%r", "%ivec", "%ivec"), functionTail),
    "OpSDotAccSat" ->
      Witness(l2Head, "OpSDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpUDotAccSat" ->
      Witness(l2Head, "OpUDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpSUDotAccSat" ->
      Witness(l2Head, "OpSUDotAccSat", Vector("%int", "%r", "%ivec", "%ivec", "%one"), functionTail),
    "OpConvertFToU"      -> Witness(l2Head, "OpConvertFToU", Vector("%int", "%r", "%fval"), functionTail),
    "OpConvertFToS"      -> Witness(l2Head, "OpConvertFToS", Vector("%int", "%r", "%fval"), functionTail),
    "OpConvertSToF"      -> Witness(l2Head, "OpConvertSToF", Vector("%float", "%r", "%one"), functionTail),
    "OpConvertUToF"      -> Witness(l2Head, "OpConvertUToF", Vector("%float", "%r", "%one"), functionTail),
    "OpUConvert"         -> Witness(l2Head, "OpUConvert", Vector("%int", "%r", "%lone"), functionTail),
    "OpSConvert"         -> Witness(l2Head, "OpSConvert", Vector("%int", "%r", "%lone"), functionTail),
    "OpFConvert"         -> Witness(l2Head, "OpFConvert", Vector("%float", "%r", "%dval"), functionTail),
    "OpQuantizeToF16"    -> Witness(l2Head, "OpQuantizeToF16", Vector("%float", "%r", "%fval"), functionTail),
    "OpConvertPtrToU"    -> Witness(l2Head, "OpConvertPtrToU", Vector("%int", "%r", "%var"), functionTail),
    "OpSatConvertSToU"   -> Witness(l2Head, "OpSatConvertSToU", Vector("%int", "%r", "%one"), functionTail),
    "OpSatConvertUToS"   -> Witness(l2Head, "OpSatConvertUToS", Vector("%int", "%r", "%one"), functionTail),
    "OpConvertUToPtr"    -> Witness(l2Head, "OpConvertUToPtr", Vector("%ptr", "%r", "%one"), functionTail),
    "OpPtrCastToGeneric" ->
      Witness(l2Head, "OpPtrCastToGeneric", Vector("%genptr", "%r", "%var"), functionTail),
    "OpGenericCastToPtr" ->
      Witness(l2Head, "OpGenericCastToPtr", Vector("%ptr", "%r", "%genval"), functionTail),
    "OpGenericCastToPtrExplicit" ->
      Witness(l2Head, "OpGenericCastToPtrExplicit", Vector("%ptr", "%r", "%genval", "Function"), functionTail),
    "OpBitcast"        -> Witness(l2Head, "OpBitcast", Vector("%int", "%r", "%fval"), functionTail),
    "OpGroupBroadcast" -> Witness(
      imageBase,
      "OpGroupBroadcast",
      Vector("%float", "%r", "%scope", "%fval", "%one"),
      ""
    ),
    "OpGroupIAdd" -> Witness(imageBase, "OpGroupIAdd", Vector("%int", "%r", "%scope", "Reduce", "%one"), ""),
    "OpGroupFMin" -> Witness(imageBase, "OpGroupFMin", Vector("%float", "%r", "%scope", "Reduce", "%fval"), ""),
    "OpGroupNonUniformBroadcast" -> Witness(
      s"; Version: 1.4\n$imageBase%undefInt = OpUndef %int\n%nullInt = OpConstantNull %int\n",
      "OpGroupNonUniformBroadcast",
      Vector("%int", "%r", "%subgroup", "%one", "%one"),
      ""
    ),
    "OpGroupNonUniformBallot" -> Witness(
      imageBase,
      "OpGroupNonUniformBallot",
      Vector("%v4int", "%r", "%subgroup", "%yes"),
      ""
    ),
    "OpGroupNonUniformShuffle" -> Witness(
      imageBase,
      "OpGroupNonUniformShuffle",
      Vector("%int", "%r", "%subgroup", "%one", "%one"),
      ""
    ),
    "OpGroupNonUniformQuadSwap" -> Witness(
      s"$imageBase%undefInt = OpUndef %int\n",
      "OpGroupNonUniformQuadSwap",
      Vector("%int", "%r", "%subgroup", "%one", "%one"),
      ""
    ),
    "OpTypeSampledImage"    -> Witness(imageBase, "OpTypeSampledImage", Vector("%si2", "%img"), ""),
    "OpSampledImage"        -> Witness(imageBase, "OpSampledImage", Vector("%si", "%r", "%imgVal", "%sampVal"), ""),
    "OpSampledImage.OpenCL" -> Witness(
      openCLSampledImageBase,
      "OpSampledImage",
      Vector("%siOCL", "%r", "%voidImgVal", "%samplerVal"),
      ""
    ),
    "OpImage"             -> Witness(imageBufferHead, "OpImage", Vector("%img", "%r", "%siVal"), ""),
    "OpImageTexelPointer" -> Witness(
      imageBase,
      "OpImageTexelPointer",
      Vector("%texelPtr", "%r", "%imagePtrVal", "%v2intVal", "%one"),
      ""
    ),
    "OpImageFetch" ->
      Witness(imageBase, "OpImageFetch", Vector("%v4float", "%r", "%imgVal", "%v2intVal", "Sample", "%one"), ""),
    "OpImageGather" -> Witness(
      imageBufferHead,
      "OpImageGather",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "%one", "Offset", "%v2intVal"),
      ""
    ),
    "OpImageGather.replicate" -> Witness(
      s"""OpCapability ReplicatedCompositesEXT
         |OpExtension "SPV_EXT_replicated_composites"
         |$imageBase%v2intRep = OpConstantCompositeReplicateEXT %v2int %one
         |""".stripMargin,
      "OpImageGather",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "%one", "ConstOffset", "%v2intRep"),
      ""
    ),
    "OpImageGather.constoffsets" -> Witness(
      imageBase,
      "OpImageGather",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "%one", "ConstOffsets", "%offsetsConst"),
      ""
    ),
    "OpImageDrefGather" ->
      Witness(imageBufferHead, "OpImageDrefGather", Vector("%v4float", "%r", "%siVal", "%v2floatVal", "%fval"), ""),
    "OpImageSampleImplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleImplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "Bias", "%fval"),
      ""
    ),
    "OpImageSampleImplicitLod.half" -> Witness(
      s"""OpCapability Float16ImageAMD
         |$imageBase""".stripMargin,
      "OpImageSampleImplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v2halfVal"),
      ""
    ),
    "OpImageSampleExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleExplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "Lod", "%fval"),
      ""
    ),
    "OpImageSampleExplicitLod.grad" -> Witness(
      imageBase,
      "OpImageSampleExplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v2floatVal", "Grad", "%v2floatVal", "%v2floatVal"),
      ""
    ),
    "OpImageSampleDrefImplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleDrefImplicitLod",
      Vector("%float", "%r", "%siVal", "%v2floatVal", "%fval"),
      ""
    ),
    "OpImageSampleDrefExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleDrefExplicitLod",
      Vector("%float", "%r", "%siVal", "%v2floatVal", "%fval", "Lod", "%fval"),
      ""
    ),
    "OpImageSampleProjImplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleProjImplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v3floatVal"),
      ""
    ),
    "OpImageSampleProjExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleProjExplicitLod",
      Vector("%v4float", "%r", "%siVal", "%v3floatVal", "Lod", "%fval"),
      ""
    ),
    "OpImageSampleProjDrefImplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleProjDrefImplicitLod",
      Vector("%float", "%r", "%siVal", "%v3floatVal", "%fval"),
      ""
    ),
    "OpImageSampleProjDrefExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSampleProjDrefExplicitLod",
      Vector("%float", "%r", "%siVal", "%v3floatVal", "%fval", "Lod", "%fval"),
      ""
    ),
    "OpImageRead" ->
      Witness(
        imageBase,
        "OpImageRead",
        Vector("%v4float", "%r", "%imgStorageVal", "%v2intVal", "MakeTexelVisible", "%scope"),
        ""
      ),
    "OpImageWrite" ->
      Witness(
        imageBase,
        "OpImageWrite",
        Vector("%imgStorageVal", "%v2intVal", "%v4float", "MakeTexelAvailable", "%scope"),
        ""
      ),
    "OpImageQuerySizeLod" -> Witness(
      imageBase,
      "OpImageQuerySizeLod",
      Vector("%v2int", "%r", "%imgVal", "%one"),
      ""
    ),
    "OpImageQueryFormat" -> Witness(imageBase, "OpImageQueryFormat", Vector("%int", "%r", "%imgVal"), ""),
    "OpImageQueryOrder"  -> Witness(imageBase, "OpImageQueryOrder", Vector("%int", "%r", "%imgVal"), ""),
    "OpImageQuerySize"   -> Witness(imageBase, "OpImageQuerySize", Vector("%v2int", "%r", "%imgStorageVal"), ""),
    "OpImageQueryLod"    ->
      Witness(imageBufferHead, "OpImageQueryLod", Vector("%v2float", "%r", "%siVal", "%v2floatVal"), ""),
    "OpImageQueryLevels"  -> Witness(imageBase, "OpImageQueryLevels", Vector("%int", "%r", "%imgVal"), ""),
    "OpImageQuerySamples" -> Witness(imageBase, "OpImageQuerySamples", Vector("%int", "%r", "%imgMSVal"), ""),
    "OpImageSparseSampleImplicitLod" ->
      Witness(
        imageBufferHead,
        "OpImageSparseSampleImplicitLod",
        Vector("%sparseStruct", "%r", "%siVal", "%v2floatVal"),
        ""
      ),
    "OpImageSparseSampleExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSparseSampleExplicitLod",
      Vector("%sparseStruct", "%r", "%siVal", "%v2floatVal", "Lod", "%fval"),
      ""
    ),
    "OpImageSparseSampleDrefImplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSparseSampleDrefImplicitLod",
      Vector("%sparseScalarStruct", "%r", "%siVal", "%v2floatVal", "%fval"),
      ""
    ),
    "OpImageSparseSampleDrefExplicitLod" -> Witness(
      imageBufferHead,
      "OpImageSparseSampleDrefExplicitLod",
      Vector("%sparseScalarStruct", "%r", "%siVal", "%v2floatVal", "%fval", "Lod", "%fval"),
      ""
    ),
    "OpImageSparseFetch" ->
      Witness(imageBase, "OpImageSparseFetch", Vector("%sparseStruct", "%r", "%imgVal", "%v2intVal"), ""),
    "OpImageSparseGather" ->
      Witness(
        imageBufferHead,
        "OpImageSparseGather",
        Vector("%sparseStruct", "%r", "%siVal", "%v2floatVal", "%one"),
        ""
      ),
    "OpImageSparseDrefGather" ->
      Witness(
        imageBufferHead,
        "OpImageSparseDrefGather",
        Vector("%sparseStruct", "%r", "%siVal", "%v2floatVal", "%fval"),
        ""
      ),
    "OpImageSparseTexelsResident" ->
      Witness(imageBase, "OpImageSparseTexelsResident", Vector("%bool", "%r", "%one"), ""),
    "OpImageSparseRead" ->
      Witness(imageBase, "OpImageSparseRead", Vector("%sparseAnyStruct", "%r", "%imgStorageVal", "%v2intVal"), ""),
    "OpExtInst.Sqrt" ->
      Witness(extendedHead, "OpExtInst", Vector("%float", "%r", "%glsl", "Sqrt", "%fval"), extendedTail),
    "OpExtInst.FAbs" ->
      Witness(extendedHead, "OpExtInst", Vector("%float", "%r", "%glsl", "FAbs", "%fval"), extendedTail),
    "OpExtInst.SAbs" -> Witness(extendedHead, "OpExtInst", Vector("%int", "%r", "%glsl", "SAbs", "%one"), extendedTail),
    "OpExtInst.FClamp" -> Witness(
      extendedHead,
      "OpExtInst",
      Vector("%float", "%r", "%glsl", "FClamp", "%fval", "%fval", "%fval"),
      extendedTail
    ),
    "OpExtInst.Step" -> Witness(
      extendedHead,
      "OpExtInst",
      Vector("%float", "%r", "%glsl", "Step", "%fval", "%fval"),
      extendedTail
    ),
    "OpExtInst.PackSnorm4x8" -> Witness(
      extendedHead,
      "OpExtInst",
      Vector("%int", "%r", "%glsl", "PackSnorm4x8", "%v4floatVal"),
      extendedTail
    ),
    "OpExtInst.UnpackDouble2x32" -> Witness(
      extendedHead,
      "OpExtInst",
      Vector("%v2int", "%r", "%glsl", "UnpackDouble2x32", "%doubleVal"),
      extendedTail
    ),
    "OpMemoryModel"    -> Witness("; Version: 1.0\n", "OpMemoryModel", Vector("Logical", "GLSL450"), ""),
    "OpDecorate"       -> Witness(vulkanBase, "OpDecorate", Vector("%privvar", "RelaxedPrecision"), ""),
    "OpMemberDecorate" ->
      Witness(
        s"$vulkanBase%memberStruct = OpTypeStruct %int\n",
        "OpMemberDecorate",
        Vector("%memberStruct", "0", "RelaxedPrecision"),
        ""
      ),
    "OpAtomicIIncrement" ->
      Witness(variableHead, "OpAtomicIIncrement", Vector("%int", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicIDecrement" ->
      Witness(variableHead, "OpAtomicIDecrement", Vector("%int", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicCompareExchangeWeak" ->
      Witness(
        variableHead,
        "OpAtomicCompareExchangeWeak",
        Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
        functionTail
      ),
    "OpAtomicISub" ->
      Witness(
        shaderVariableHead,
        "OpAtomicISub",
        Vector("%int", "%v", "%wgvar", "%scope", "%sem", "%one"),
        functionTail
      ),
    "OpAtomicSMin" ->
      Witness(variableHead, "OpAtomicSMin", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicUMin" ->
      Witness(variableHead, "OpAtomicUMin", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicSMax" ->
      Witness(variableHead, "OpAtomicSMax", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicUMax" ->
      Witness(variableHead, "OpAtomicUMax", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicAnd" ->
      Witness(variableHead, "OpAtomicAnd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicOr" ->
      Witness(variableHead, "OpAtomicOr", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicXor" ->
      Witness(variableHead, "OpAtomicXor", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicFlagTestAndSet" ->
      Witness(variableHead, "OpAtomicFlagTestAndSet", Vector("%bool", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicFlagClear" ->
      Witness(variableHead, "OpAtomicFlagClear", Vector("%var", "%scope", "%sem"), functionTail),
    "OpAtomicFMinEXT" ->
      Witness(
        floatVariableHead,
        "OpAtomicFMinEXT",
        Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      ),
    "OpAtomicFMaxEXT" ->
      Witness(
        floatVariableHead,
        "OpAtomicFMaxEXT",
        Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      ),
    "OpAtomicFAddEXT" ->
      Witness(
        floatVariableHead,
        "OpAtomicFAddEXT",
        Vector("%float", "%v", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      ),
    "OpGroupNonUniformElect" ->
      Witness(functionHead, "OpGroupNonUniformElect", Vector("%bool", "%r", "%subgroup"), functionTail),
    "OpGroupNonUniformAll" ->
      Witness(functionHead, "OpGroupNonUniformAll", Vector("%bool", "%r", "%subgroup", "%yes"), functionTail),
    "OpGroupNonUniformAny" ->
      Witness(functionHead, "OpGroupNonUniformAny", Vector("%bool", "%r", "%subgroup", "%yes"), functionTail),
    "OpGroupNonUniformAllEqual" ->
      Witness(functionHead, "OpGroupNonUniformAllEqual", Vector("%bool", "%r", "%subgroup", "%one"), functionTail),
    "OpGroupNonUniformBroadcastFirst" ->
      Witness(functionHead, "OpGroupNonUniformBroadcastFirst", Vector("%int", "%r", "%subgroup", "%one"), functionTail),
    "OpGroupNonUniformInverseBallot" ->
      Witness(l2Head, "OpGroupNonUniformInverseBallot", Vector("%bool", "%r", "%subgroup", "%ivec"), functionTail),
    "OpGroupNonUniformBallotBitExtract" ->
      Witness(
        l2Head,
        "OpGroupNonUniformBallotBitExtract",
        Vector("%bool", "%r", "%subgroup", "%ivec", "%one"),
        functionTail
      ),
    "OpGroupNonUniformBallotBitCount" ->
      Witness(
        l2Head,
        "OpGroupNonUniformBallotBitCount",
        Vector("%int", "%r", "%subgroup", "Reduce", "%ivec"),
        functionTail
      ),
    "OpGroupNonUniformBallotFindLSB" ->
      Witness(l2Head, "OpGroupNonUniformBallotFindLSB", Vector("%int", "%r", "%subgroup", "%ivec"), functionTail),
    "OpGroupNonUniformBallotFindMSB" ->
      Witness(l2Head, "OpGroupNonUniformBallotFindMSB", Vector("%int", "%r", "%subgroup", "%ivec"), functionTail),
    "OpGroupNonUniformShuffleXor" ->
      Witness(
        functionHead,
        "OpGroupNonUniformShuffleXor",
        Vector("%int", "%r", "%subgroup", "%one", "%one"),
        functionTail
      ),
    "OpGroupNonUniformShuffleUp" ->
      Witness(
        functionHead,
        "OpGroupNonUniformShuffleUp",
        Vector("%int", "%r", "%subgroup", "%one", "%one"),
        functionTail
      ),
    "OpGroupNonUniformShuffleDown" ->
      Witness(
        functionHead,
        "OpGroupNonUniformShuffleDown",
        Vector("%int", "%r", "%subgroup", "%one", "%one"),
        functionTail
      ),
    "OpGroupNonUniformIAdd" ->
      Witness(functionHead, "OpGroupNonUniformIAdd", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformFAdd" ->
      Witness(
        functionHead,
        "OpGroupNonUniformFAdd",
        Vector("%float", "%r", "%subgroup", "Reduce", "%fval"),
        functionTail
      ),
    "OpGroupNonUniformIMul" ->
      Witness(functionHead, "OpGroupNonUniformIMul", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformFMul" ->
      Witness(
        functionHead,
        "OpGroupNonUniformFMul",
        Vector("%float", "%r", "%subgroup", "Reduce", "%fval"),
        functionTail
      ),
    "OpGroupNonUniformSMin" ->
      Witness(functionHead, "OpGroupNonUniformSMin", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformUMin" ->
      Witness(functionHead, "OpGroupNonUniformUMin", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformFMin" ->
      Witness(
        functionHead,
        "OpGroupNonUniformFMin",
        Vector("%float", "%r", "%subgroup", "Reduce", "%fval"),
        functionTail
      ),
    "OpGroupNonUniformSMax" ->
      Witness(functionHead, "OpGroupNonUniformSMax", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformUMax" ->
      Witness(functionHead, "OpGroupNonUniformUMax", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupNonUniformFMax" ->
      Witness(
        functionHead,
        "OpGroupNonUniformFMax",
        Vector("%float", "%r", "%subgroup", "Reduce", "%fval"),
        functionTail
      ),
    "OpGroupNonUniformBitwiseAnd" ->
      Witness(
        functionHead,
        "OpGroupNonUniformBitwiseAnd",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupNonUniformBitwiseOr" ->
      Witness(
        functionHead,
        "OpGroupNonUniformBitwiseOr",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupNonUniformBitwiseXor" ->
      Witness(
        functionHead,
        "OpGroupNonUniformBitwiseXor",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupNonUniformLogicalAnd" ->
      Witness(
        functionHead,
        "OpGroupNonUniformLogicalAnd",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpGroupNonUniformLogicalOr" ->
      Witness(
        functionHead,
        "OpGroupNonUniformLogicalOr",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpGroupNonUniformLogicalXor" ->
      Witness(
        functionHead,
        "OpGroupNonUniformLogicalXor",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpGroupNonUniformQuadBroadcast" ->
      Witness(
        s"; Version: 1.4\n$undefIntHead",
        "OpGroupNonUniformQuadBroadcast",
        Vector("%int", "%r", "%subgroup", "%one", "%one"),
        functionTail
      ),
    "OpGroupNonUniformRotateKHR" ->
      Witness(
        undefIntHead,
        "OpGroupNonUniformRotateKHR",
        Vector("%int", "%r", "%subgroup", "%one", "%one", "%one"),
        functionTail
      ),
    "OpSubgroupBallotKHR" ->
      Witness(l2Head, "OpSubgroupBallotKHR", Vector("%ivec4", "%r", "%yes"), functionTail),
    "OpSubgroupFirstInvocationKHR" ->
      Witness(l2Head, "OpSubgroupFirstInvocationKHR", Vector("%int", "%r", "%one"), functionTail),
    "OpSubgroupReadInvocationKHR" ->
      Witness(l2Head, "OpSubgroupReadInvocationKHR", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSubgroupAllKHR" ->
      Witness(l2Head, "OpSubgroupAllKHR", Vector("%bool", "%r", "%yes"), functionTail),
    "OpSubgroupAnyKHR" ->
      Witness(l2Head, "OpSubgroupAnyKHR", Vector("%bool", "%r", "%yes"), functionTail),
    "OpSubgroupAllEqualKHR" ->
      Witness(l2Head, "OpSubgroupAllEqualKHR", Vector("%bool", "%r", "%yes"), functionTail),
    "OpAssumeTrueKHR" ->
      Witness(functionHead, "OpAssumeTrueKHR", Vector("%yes"), functionTail),
    "OpExpectKHR" ->
      Witness(functionHead, "OpExpectKHR", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpConvertFToBF16INTEL" ->
      Witness(bf16Head, "OpConvertFToBF16INTEL", Vector("%short", "%r", "%fval"), functionTail),
    "OpConvertBF16ToFINTEL" ->
      Witness(bf16Head, "OpConvertBF16ToFINTEL", Vector("%float", "%r", "%shortVal"), functionTail),
    "OpSubgroupShuffleINTEL" ->
      Witness(functionHead, "OpSubgroupShuffleINTEL", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSubgroupShuffleDownINTEL" ->
      Witness(
        functionHead,
        "OpSubgroupShuffleDownINTEL",
        Vector("%int", "%r", "%one", "%one", "%one"),
        functionTail
      ),
    "OpSubgroupShuffleUpINTEL" ->
      Witness(
        functionHead,
        "OpSubgroupShuffleUpINTEL",
        Vector("%int", "%r", "%one", "%one", "%one"),
        functionTail
      ),
    "OpSubgroupShuffleXorINTEL" ->
      Witness(functionHead, "OpSubgroupShuffleXorINTEL", Vector("%int", "%r", "%one", "%one"), functionTail),
    "OpSubgroupBlockReadINTEL" ->
      Witness(memoryHead, "OpSubgroupBlockReadINTEL", Vector("%int", "%r", "%var"), functionTail),
    "OpSubgroupBlockWriteINTEL" ->
      Witness(memoryHead, "OpSubgroupBlockWriteINTEL", Vector("%var", "%one"), functionTail),
    "OpSubgroupImageBlockReadINTEL" ->
      Witness(
        imageFunctionHead,
        "OpSubgroupImageBlockReadINTEL",
        Vector("%int", "%r", "%imgStorageVal", "%v2intVal"),
        functionTail
      ),
    "OpSubgroupImageBlockWriteINTEL" ->
      Witness(
        imageFunctionHead,
        "OpSubgroupImageBlockWriteINTEL",
        Vector("%imgStorageVal", "%v2intVal", "%one"),
        functionTail
      ),
    "OpGroupIMulKHR" ->
      Witness(functionHead, "OpGroupIMulKHR", Vector("%int", "%r", "%subgroup", "Reduce", "%one"), functionTail),
    "OpGroupFMulKHR" ->
      Witness(functionHead, "OpGroupFMulKHR", Vector("%float", "%r", "%subgroup", "Reduce", "%fval"), functionTail),
    "OpGroupBitwiseAndKHR" ->
      Witness(
        functionHead,
        "OpGroupBitwiseAndKHR",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupBitwiseOrKHR" ->
      Witness(
        functionHead,
        "OpGroupBitwiseOrKHR",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupBitwiseXorKHR" ->
      Witness(
        functionHead,
        "OpGroupBitwiseXorKHR",
        Vector("%int", "%r", "%subgroup", "Reduce", "%one"),
        functionTail
      ),
    "OpGroupLogicalAndKHR" ->
      Witness(
        functionHead,
        "OpGroupLogicalAndKHR",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpGroupLogicalOrKHR" ->
      Witness(
        functionHead,
        "OpGroupLogicalOrKHR",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpGroupLogicalXorKHR" ->
      Witness(
        functionHead,
        "OpGroupLogicalXorKHR",
        Vector("%bool", "%r", "%subgroup", "Reduce", "%yes"),
        functionTail
      ),
    "OpMaskedGatherINTEL" ->
      Witness(
        maskedHead,
        "OpMaskedGatherINTEL",
        Vector("%ivec4", "%r", "%ptrvecVal", "0", "%maskVal", "%one"),
        functionTail
      ),
    "OpMaskedScatterINTEL" ->
      Witness(maskedHead, "OpMaskedScatterINTEL", Vector("%ivecVal", "%ptrvecVal", "0", "%maskVal"), functionTail),
    "OpPtrDiff" ->
      Witness(variableHead, "OpPtrDiff", Vector("%int", "%r", "%var", "%var"), functionTail),
    "OpNamedBarrierInitialize" ->
      Witness(namedBarrierHead, "OpNamedBarrierInitialize", Vector("%nb", "%r", "%one"), functionTail),
    "OpMemoryNamedBarrier" ->
      Witness(namedBarrierHead, "OpMemoryNamedBarrier", Vector("%nbVal", "%subgroup", "%sem"), functionTail),
    "OpConstantSampler" ->
      Witness(samplerHead, "OpConstantSampler", Vector("%sampler", "%r", "ClampToEdge", "0", "Nearest"), ""),
    "OpAtomicFAddEXT.fp16x2" ->
      Witness(
        atomicVectorHead(true),
        "OpAtomicFAddEXT",
        Vector("%v2half", "%r", "%var2half", "%scope", "%sem", "%val2half"),
        functionTail
      ),
    "OpAtomicFAddEXT.fp16x4" ->
      Witness(
        atomicVectorHead(true),
        "OpAtomicFAddEXT",
        Vector("%v4half", "%r", "%var4half", "%scope", "%sem", "%val4half"),
        functionTail
      ),
    "OpAtomicFAddEXT.noCapability" ->
      Witness(
        atomicVectorHead(false),
        "OpAtomicFAddEXT",
        Vector("%float", "%r", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      ),
    "OpAtomicExchange.fp16x2" ->
      Witness(
        atomicVectorHead(true),
        "OpAtomicExchange",
        Vector("%v2half", "%r", "%var2half", "%scope", "%sem", "%val2half"),
        functionTail
      ),
    "OpAtomicExchange.fp16x4" ->
      Witness(
        atomicVectorHead(true),
        "OpAtomicExchange",
        Vector("%v4half", "%r", "%var4half", "%scope", "%sem", "%val4half"),
        functionTail
      ),
    "OpAtomicExchange.noCapability" ->
      Witness(
        atomicVectorHead(false),
        "OpAtomicExchange",
        Vector("%float", "%r", "%fvar", "%scope", "%sem", "%fval"),
        functionTail
      ),
    "OpTypeCooperativeMatrixKHR" ->
      Witness(
        coopHead,
        "OpTypeCooperativeMatrixKHR",
        Vector("%matD", "%float", "%subgroup", "%specValue", "%specValue", "%nullValue"),
        ""
      ),
    "OpCooperativeMatrixLengthKHR" ->
      Witness(coopHead, "OpCooperativeMatrixLengthKHR", Vector("%int", "%r", "%matC"), functionTail),
    "OpCooperativeMatrixLoadKHR" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixLoadKHR",
        Vector("%matC", "%r", "%var", "%specValue", "%stride"),
        functionTail
      ),
    "OpCooperativeMatrixStoreKHR" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixStoreKHR",
        Vector("%var", "%matCVal", "%specValue", "%stride"),
        functionTail
      ),
    "OpCooperativeMatrixMulAddKHR" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixMulAddKHR",
        Vector("%matC", "%r", "%matAVal", "%matBVal", "%matCVal"),
        functionTail
      ),
    "OpTypeCooperativeMatrixNV" ->
      Witness(
        coopHead,
        "OpTypeCooperativeMatrixNV",
        Vector("%matNV", "%float", "%subgroup", "%specValue", "%specValue"),
        ""
      ),
    "OpCooperativeMatrixLoadNV" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixLoadNV",
        Vector("%matNVC", "%r", "%wgvar", "%stride", "%colMajor", "None"),
        functionTail
      ),
    "OpCooperativeMatrixStoreNV" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixStoreNV",
        Vector("%wgvar", "%matNVCVal", "%stride", "%colMajor", "None"),
        functionTail
      ),
    "OpCooperativeMatrixLengthNV" ->
      Witness(coopTypes, "OpCooperativeMatrixLengthNV", Vector("%int", "%r", "%matNVC"), ""),
    "OpCooperativeMatrixMulAddNV" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixMulAddNV",
        Vector("%matNVC", "%r", "%matNVAVal", "%matNVAVal", "%matNVCVal"),
        functionTail
      ),
    "OpCooperativeMatrixConvertNV" ->
      Witness(coopHead, "OpCooperativeMatrixConvertNV", Vector("%matC", "%r", "%matCVal"), functionTail),
    "OpCooperativeMatrixReduceNV" ->
      Witness(coopHead, "OpCooperativeMatrixReduceNV", Vector("%matC", "%r", "%matCVal", "Row", "%main"), functionTail),
    "OpCooperativeMatrixLoadTensorNV" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixLoadTensorNV",
        Vector("%matC", "%r", "%var", "%matCVal", "%tlayoutVal", "None", "None"),
        functionTail
      ),
    "OpCooperativeMatrixStoreTensorNV" ->
      Witness(
        coopHead,
        "OpCooperativeMatrixStoreTensorNV",
        Vector("%var", "%matCVal", "%tlayoutVal", "None", "None"),
        functionTail
      ),
    "OpCooperativeMatrixPerElementOpNV" ->
      Witness(coopHead, "OpCooperativeMatrixPerElementOpNV", Vector("%matC", "%r", "%matCVal", "%main"), functionTail),
    "OpCooperativeMatrixTransposeNV" ->
      Witness(coopHead, "OpCooperativeMatrixTransposeNV", Vector("%matC", "%r", "%matCVal"), functionTail),
    "OpTypeVectorIdEXT" ->
      Witness(cvecHead, "OpTypeCooperativeVectorNV", Vector("%cvec2", "%float", "%specValue"), ""),
    "OpCooperativeVectorLoadNV" ->
      Witness(cvecHead, "OpCooperativeVectorLoadNV", Vector("%cvec", "%r", "%parrVar", "%one", "None"), functionTail),
    "OpCooperativeVectorStoreNV" ->
      Witness(cvecHead, "OpCooperativeVectorStoreNV", Vector("%parrVar", "%one", "%cvecVal", "None"), functionTail),
    "OpCooperativeVectorMatrixMulAddNV" ->
      Witness(
        cvecHead,
        "OpCooperativeVectorMatrixMulAddNV",
        Vector(
          "%cvec",
          "%r",
          "%cvecVal",
          "%one",
          "%parrVar",
          "%one",
          "%one",
          "%parrVar",
          "%one",
          "%one",
          "%one",
          "%one",
          "%one",
          "%yes"
        ),
        functionTail
      ),
    "OpCooperativeVectorMatrixMulNV" ->
      Witness(
        cvecHead,
        "OpCooperativeVectorMatrixMulNV",
        Vector("%cvec", "%r", "%cvecVal", "%one", "%parrVar", "%one", "%one", "%one", "%one", "%one", "%yes"),
        functionTail
      ),
    "OpCooperativeVectorOuterProductAccumulateNV" ->
      Witness(
        cvecHead,
        "OpCooperativeVectorOuterProductAccumulateNV",
        Vector("%parrVar", "%one", "%cvecVal", "%cvecVal", "%one", "%one", "%one"),
        functionTail
      ),
    "OpCooperativeVectorReduceSumAccumulateNV" ->
      Witness(
        cvecHead,
        "OpCooperativeVectorReduceSumAccumulateNV",
        Vector("%parrVar", "%one", "%cvecVal"),
        functionTail
      ),
    "OpTypeTensorARM" ->
      Witness(armTypes, "OpTypeTensorARM", Vector("%tensor2", "%float", "%specValue", "%arrVal"), ""),
    "OpTensorReadARM" ->
      Witness(armHead, "OpTensorReadARM", Vector("%float", "%r", "%tensorVal", "%coordVal", "NoneARM"), functionTail),
    "OpTensorWriteARM" ->
      Witness(armHead, "OpTensorWriteARM", Vector("%tensorVal", "%coordVal", "%one", "NoneARM"), functionTail),
    "OpTensorQuerySizeARM" ->
      Witness(armHead, "OpTensorQuerySizeARM", Vector("%int", "%r", "%tensorVal", "%specValue"), functionTail),
    "OpSubgroupMatrixMultiplyAccumulateINTEL" ->
      Witness(
        functionHead,
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        Vector("%int", "%r", "%one", "%one", "%one", "%one"),
        functionTail
      ),
    "OpAliasDomainDeclINTEL" -> Witness(base, "OpAliasDomainDeclINTEL", Vector("%domain", "%one"), ""),
    "OpAliasScopeDeclINTEL"  ->
      Witness(
        s"$base%aliasDomain = OpAliasDomainDeclINTEL\n",
        "OpAliasScopeDeclINTEL",
        Vector("%aliasScope", "%aliasDomain"),
        ""
      ),
    "OpAliasScopeListDeclINTEL" ->
      Witness(
        s"$base%aliasDomain = OpAliasDomainDeclINTEL\n%aliasScope = OpAliasScopeDeclINTEL %aliasDomain\n",
        "OpAliasScopeListDeclINTEL",
        Vector("%aliasList", "%aliasScope"),
        ""
      ),
    "OpTypeStructContinuedINTEL" ->
      Witness(base, "OpTypeStructContinuedINTEL", Vector("%float", "%int"), ""),
    "OpConstantCompositeContinuedINTEL" ->
      Witness(
        s"$base%two = OpConstant %int 2\n%arr = OpTypeArray %int %two\n%composite = OpConstantComposite %arr %one %one\n",
        "OpConstantCompositeContinuedINTEL",
        Vector("%one", "%two"),
        ""
      ),
    "OpSpecConstantCompositeContinuedINTEL" ->
      Witness(
        s"$base%two = OpConstant %int 2\n%arr = OpTypeArray %int %two\n%spec = OpSpecConstantComposite %arr %one %one\n",
        "OpSpecConstantCompositeContinuedINTEL",
        Vector("%one", "%two"),
        ""
      ),
    "OpVariableLengthArrayINTEL" ->
      Witness(functionHead, "OpVariableLengthArrayINTEL", Vector("%ptr", "%vla", "%one"), functionTail),
    "OpRestoreMemoryINTEL" ->
      Witness(
        s"$functionHead%saved = OpSaveMemoryINTEL %ptr\n",
        "OpRestoreMemoryINTEL",
        Vector("%saved"),
        functionTail
      ),
    "OpUntypedVariableLengthArrayINTEL" ->
      Witness(
        functionHead,
        "OpUntypedVariableLengthArrayINTEL",
        Vector("%uptr", "%uvla", "%int", "%one"),
        functionTail
      ),
    "OpSubgroup2DBlockLoadINTEL" ->
      Witness(
        blockHead,
        "OpSubgroup2DBlockLoadINTEL",
        Vector("%one", "%one", "%one", "%one", "%cptrVal", "%one", "%one", "%one", "%vivec2Val", "%elemVal"),
        functionTail
      ),
    "OpSubgroup2DBlockLoadTransposeINTEL" ->
      Witness(
        blockHead,
        "OpSubgroup2DBlockLoadTransposeINTEL",
        Vector("%one", "%one", "%one", "%one", "%cptrVal", "%one", "%one", "%one", "%vivec2Val", "%elemVal"),
        functionTail
      ),
    "OpSubgroup2DBlockLoadTransformINTEL" ->
      Witness(
        blockHead,
        "OpSubgroup2DBlockLoadTransformINTEL",
        Vector("%one", "%one", "%one", "%one", "%cptrVal", "%one", "%one", "%one", "%vivec2Val", "%elemVal"),
        functionTail
      ),
    "OpSubgroup2DBlockPrefetchINTEL" ->
      Witness(
        blockHead,
        "OpSubgroup2DBlockPrefetchINTEL",
        Vector("%one", "%one", "%one", "%one", "%cptrVal", "%one", "%one", "%one", "%vivec2Val"),
        functionTail
      ),
    "OpSubgroup2DBlockStoreINTEL" ->
      Witness(
        blockHead,
        "OpSubgroup2DBlockStoreINTEL",
        Vector("%one", "%one", "%one", "%one", "%elemVal", "%cptrVal", "%one", "%one", "%one", "%vivec2Val"),
        functionTail
      ),
    "OpPredicatedLoadINTEL" ->
      Witness(
        blockHead,
        "OpPredicatedLoadINTEL",
        Vector("%int", "%r", "%ptrVal", "%yes", "%one", "None"),
        functionTail
      ),
    "OpPredicatedStoreINTEL" ->
      Witness(blockHead, "OpPredicatedStoreINTEL", Vector("%ptrVal", "%one", "%yes", "None"), functionTail),
    "OpSubgroupBlockPrefetchINTEL" ->
      Witness(
        blockHead,
        "OpSubgroupBlockPrefetchINTEL",
        Vector("%cptrVal", "%one", "None"),
        functionTail
      ),
    "OpConvertHandleToImageINTEL" ->
      Witness(bindlessHead, "OpConvertHandleToImageINTEL", Vector("%img", "%r", "%intPtrVal"), ""),
    "OpConvertHandleToSamplerINTEL" ->
      Witness(bindlessHead, "OpConvertHandleToSamplerINTEL", Vector("%sampler", "%r", "%intPtrVal"), ""),
    "OpConvertHandleToSampledImageINTEL" ->
      Witness(bindlessHead, "OpConvertHandleToSampledImageINTEL", Vector("%si", "%r", "%intPtrVal"), ""),
    "OpConstantFunctionPointerINTEL" ->
      Witness(
        s"$base%fnPtrType = OpTypePointer CodeSectionINTEL %fn\n%main = OpFunction %void None %fn\n%entry = OpLabel\n",
        "OpConstantFunctionPointerINTEL",
        Vector("%fnPtrType", "%fp", "%main"),
        functionTail
      ),
    "OpConditionalExtensionINTEL" ->
      Witness(
        s"$base%specTrue = OpSpecConstantTrue %bool\n",
        "OpConditionalExtensionINTEL",
        Vector("%specTrue", "\"SPV_INTEL_function_variants\""),
        ""
      ),
    "OpConditionalEntryPointINTEL" ->
      Witness(
        variantHead,
        "OpConditionalEntryPointINTEL",
        Vector("%specTrue", "GLCompute", "%main", "\"main\"", "%wgvar"),
        functionTail
      ),
    "OpConditionalCapabilityINTEL" ->
      Witness(
        s"$base%specTrue = OpSpecConstantTrue %bool\n",
        "OpConditionalCapabilityINTEL",
        Vector("%specTrue", "Shader"),
        ""
      ),
    "OpRawAccessChainNV" ->
      Witness(
        s"$base%sbptr = OpTypePointer StorageBuffer %int\n%sbvar = OpVariable %sbptr StorageBuffer\n",
        "OpRawAccessChainNV",
        Vector("%sbptr", "%r", "%sbvar", "%one", "%zero", "%zero", "None"),
        ""
      ),
    "OpExtractSubArrayQCOM" ->
      Witness(
        s"$base%two = OpConstant %int 2\n%arr = OpTypeArray %int %two\n%arrVal = OpConstantComposite %arr %one %one\n",
        "OpExtractSubArrayQCOM",
        Vector("%arr", "%r", "%arrVal", "%minus"),
        ""
      ),
    "OpBitCastArrayQCOM" ->
      Witness(
        s"$base%two = OpConstant %int 2\n%arr = OpTypeArray %int %two\n%arrVal = OpConstantComposite %arr %one %one\n" +
          "%main = OpFunction %void None %fn\n%entry = OpLabel\n",
        "OpBitCastArrayQCOM",
        Vector("%arr", "%r", "%arrVal"),
        functionTail
      ),
    "OpTypeTensorLayoutNV" ->
      Witness(
        s"$base%nonconst = OpIAdd %int %one %one\n",
        "OpTypeTensorLayoutNV",
        Vector("%tlayout", "%one", "%zero"),
        ""
      ),
    "OpTypeTensorViewNV" ->
      Witness(
        s"$base%nonconst = OpIAdd %int %one %one\n",
        "OpTypeTensorViewNV",
        Vector("%tview", "%one", "%yes", "%zero"),
        ""
      ),
    "OpTensorLayoutSetBlockSizeNV" ->
      Witness(
        tensorAddressingHead,
        "OpTensorLayoutSetBlockSizeNV",
        Vector("%tlayout", "%r", "%tlayoutVal", "%one"),
        ""
      ),
    "OpTensorLayoutSetDimensionNV" ->
      Witness(
        tensorAddressingHead,
        "OpTensorLayoutSetDimensionNV",
        Vector("%tlayout", "%r", "%tlayoutVal", "%one"),
        ""
      ),
    "OpTensorLayoutSetStrideNV" ->
      Witness(tensorAddressingHead, "OpTensorLayoutSetStrideNV", Vector("%tlayout", "%r", "%tlayoutVal", "%one"), ""),
    "OpTensorLayoutSliceNV" ->
      Witness(tensorAddressingHead, "OpTensorLayoutSliceNV", Vector("%tlayout", "%r", "%tlayoutVal", "%one"), ""),
    "OpTensorLayoutSetClampValueNV" ->
      Witness(
        tensorAddressingHead,
        "OpTensorLayoutSetClampValueNV",
        Vector("%tlayout", "%r", "%tlayoutVal", "%one"),
        ""
      ),
    "OpTensorViewSetDimensionNV" ->
      Witness(tensorAddressingHead, "OpTensorViewSetDimensionNV", Vector("%tview", "%r", "%tviewVal", "%one"), ""),
    "OpTensorViewSetStrideNV" ->
      Witness(tensorAddressingHead, "OpTensorViewSetStrideNV", Vector("%tview", "%r", "%tviewVal", "%one"), ""),
    "OpTensorViewSetClipNV" ->
      Witness(
        tensorAddressingHead,
        "OpTensorViewSetClipNV",
        Vector("%tview", "%r", "%tviewVal", "%one", "%one", "%one", "%one"),
        ""
      ),
    "OpSubgroupImageMediaBlockReadINTEL" ->
      Witness(
        imageFunctionHead,
        "OpSubgroupImageMediaBlockReadINTEL",
        Vector("%int", "%r", "%imgStorageVal", "%v2intVal", "%one", "%one"),
        functionTail
      ),
    "OpSubgroupImageMediaBlockWriteINTEL" ->
      Witness(
        imageFunctionHead,
        "OpSubgroupImageMediaBlockWriteINTEL",
        Vector("%imgStorageVal", "%v2intVal", "%one", "%one", "%one"),
        functionTail
      ),
    "OpFmaKHR" ->
      Witness(functionHead, "OpFmaKHR", Vector("%float", "%r", "%fval", "%fval", "%fval"), functionTail),
    "OpFreezeKHR" ->
      Witness(functionHead, "OpFreezeKHR", Vector("%int", "%r", "%one"), functionTail),
    "OpRoundFToTF32INTEL" ->
      Witness(functionHead, "OpRoundFToTF32INTEL", Vector("%float", "%r", "%fval"), functionTail),
    "OpArithmeticFenceEXT" ->
      Witness(functionHead, "OpArithmeticFenceEXT", Vector("%float", "%r", "%fval"), functionTail)
  ) ++ openCLWitnesses ++ atomicWitnesses ++ atomicExtraWitnesses ++ relationalWitnesses ++ bitWitnesses ++
    groupArithmeticWitnesses ++ t546Witnesses ++ partitionedWitnesses

  private val partitionedWitnesses: Map[String, Witness] =
    Vector("OpGroupNonUniformIAdd", "OpGroupNonUniformBitwiseAnd").map { opcode =>
      s"$opcode.partitioned" -> Witness(
        l2Head,
        opcode,
        Vector("%int", "%r", "%subgroup", "PartitionedReduceEXT", "%one", "%ivec"),
        functionTail
      )
    }.toMap

  private val groupArithmeticWitnesses: Map[String, Witness] = {
    val instructions = Vector(
      ("OpGroupNonUniformIAdd", "%int", "%one"),
      ("OpGroupNonUniformIMul", "%int", "%one"),
      ("OpGroupNonUniformSMin", "%int", "%one"),
      ("OpGroupNonUniformSMax", "%int", "%one"),
      ("OpGroupNonUniformBitwiseAnd", "%int", "%one"),
      ("OpGroupNonUniformBitwiseOr", "%int", "%one"),
      ("OpGroupNonUniformBitwiseXor", "%int", "%one"),
      ("OpGroupNonUniformUMin", "%int", "%one"),
      ("OpGroupNonUniformUMax", "%int", "%one"),
      ("OpGroupNonUniformFAdd", "%float", "%fval"),
      ("OpGroupNonUniformFMul", "%float", "%fval"),
      ("OpGroupNonUniformFMin", "%float", "%fval"),
      ("OpGroupNonUniformFMax", "%float", "%fval"),
      ("OpGroupNonUniformLogicalAnd", "%bool", "%yes"),
      ("OpGroupNonUniformLogicalOr", "%bool", "%yes"),
      ("OpGroupNonUniformLogicalXor", "%bool", "%yes")
    )
    instructions.map { (opcode, result, value) =>
      s"$opcode.cluster" -> Witness(
        undefIntHead,
        opcode,
        Vector(result, "%r", "%subgroup", "Reduce", value, "%one"),
        functionTail
      )
    }.toMap
  }

  private val t546Witnesses: Map[String, Witness] = {
    val intel = Vector(
      "OpUCountLeadingZerosINTEL",
      "OpUCountTrailingZerosINTEL",
      "OpAbsISubINTEL",
      "OpAbsUSubINTEL",
      "OpIAddSatINTEL",
      "OpUAddSatINTEL",
      "OpIAverageINTEL",
      "OpUAverageINTEL",
      "OpIAverageRoundedINTEL",
      "OpUAverageRoundedINTEL",
      "OpISubSatINTEL",
      "OpUSubSatINTEL",
      "OpIMul32x16INTEL",
      "OpUMul32x16INTEL"
    )
    val unary          = Set("OpUCountLeadingZerosINTEL", "OpUCountTrailingZerosINTEL")
    val intelWitnesses = intel.map { opcode =>
      val operands =
        if (unary(opcode)) Vector("%int", "%r", "%one")
        else Vector("%int", "%r", "%one", "%one")
      opcode -> Witness(s"$functionHead%lone = OpConstant %long 1\n", opcode, operands, functionTail)
    }.toMap
    val replicateHead =
      s"$base%two = OpConstant %int 2\n%arr2 = OpTypeArray %int %two\n%spec = OpSpecConstant %int 2\n"
    val replicateFunction =
      s"$replicateHead%main = OpFunction %void None %fn\n%entry = OpLabel\n"
    intelWitnesses ++ Map(
      "OpGroupNonUniformPartitionEXT" ->
        Witness(l2Head, "OpGroupNonUniformPartitionEXT", Vector("%ivec4", "%r", "%one"), functionTail),
      "OpConstantCompositeReplicateEXT" ->
        Witness(replicateHead, "OpConstantCompositeReplicateEXT", Vector("%arr2", "%c", "%one"), ""),
      "OpSpecConstantCompositeReplicateEXT" ->
        Witness(replicateHead, "OpSpecConstantCompositeReplicateEXT", Vector("%arr2", "%c", "%spec"), ""),
      "OpCompositeConstructReplicateEXT" ->
        Witness(replicateFunction, "OpCompositeConstructReplicateEXT", Vector("%arr2", "%c", "%one"), functionTail),
      "OpBitcastExtractEXT" ->
        Witness(
          s"$functionHead%lone = OpConstant %long 1\n",
          "OpBitcastExtractEXT",
          Vector("%int", "%r", "%lone", "%one"),
          functionTail
        ),
      "OpBitwiseFunctionINTEL" ->
        Witness(
          undefIntHead,
          "OpBitwiseFunctionINTEL",
          Vector("%int", "%r", "%one", "%one", "%one", "%one"),
          functionTail
        ),
      "OpCompositeConstructCoopMatQCOM" ->
        Witness(qcomHead, "OpCompositeConstructCoopMatQCOM", Vector("%matQA", "%r", "%arr1Val"), functionTail),
      "OpCompositeExtractCoopMatQCOM" ->
        Witness(qcomHead, "OpCompositeExtractCoopMatQCOM", Vector("%arr1", "%r", "%matQAVal"), functionTail),
      "OpSubgroupMatrixMultiplyAccumulateINTEL.Mask" ->
        Witness(
          functionHead,
          "OpSubgroupMatrixMultiplyAccumulateINTEL",
          Vector("%int", "%r", "%one", "%one", "%one", "%one", "MatrixASignedComponentsINTEL"),
          functionTail
        ),
      "OpCooperativeMatrixLoadTensorNV.TensorView" ->
        Witness(
          tensorHead,
          "OpCooperativeMatrixLoadTensorNV",
          Vector("%matC", "%r", "%sbvar", "%matCVal", "%tlayoutVal", "None", "TensorView %tview"),
          functionTail
        ),
      "OpCooperativeMatrixLoadTensorNV.DecodeFunc" ->
        Witness(
          tensorHead,
          "OpCooperativeMatrixLoadTensorNV",
          Vector("%matC", "%r", "%sbvar", "%matCVal", "%tlayoutVal", "None", "DecodeFunc %main"),
          functionTail
        ),
      "OpCooperativeMatrixPerElementOpNV.Operands" ->
        Witness(
          perElementHead,
          "OpCooperativeMatrixPerElementOpNV",
          Vector("%matC", "%r", "%matCVal", "%perFunc", "%fval"),
          functionTail
        ),
      "OpCooperativeMatrixStoreTensorNV.TensorView" ->
        Witness(
          tensorHead,
          "OpCooperativeMatrixStoreTensorNV",
          Vector("%sbvar", "%matCVal", "%tlayoutVal", "None", "TensorView %tview"),
          functionTail
        ),
      "OpFunctionPointerCallINTEL" ->
        Witness(funcPtrHead, "OpFunctionPointerCallINTEL", Vector("%void", "%r", "%fp", "%one"), functionTail),
      "OpCompositeConstructContinuedINTEL" ->
        Witness(continuedHead, "OpCompositeConstructContinuedINTEL", Vector("%one"), functionTail),
      "OpSubgroupBlockPrefetchINTEL.Mask" ->
        Witness(
          aliasScopeHead,
          "OpSubgroupBlockPrefetchINTEL",
          Vector("%cptrVal", "%one", "AliasScopeINTELMask %scopeList"),
          functionTail
        ),
      "OpConditionalCopyObjectINTEL" ->
        Witness(
          variantCopyHead,
          "OpConditionalCopyObjectINTEL",
          Vector("%int", "%r", "%specTrue", "%one", "%specFalse", "%one"),
          functionTail
        ),
      "OpImageSparseTexelsResident.Resident" ->
        Witness(sparseResidentHead, "OpImageSparseTexelsResident", Vector("%bool", "%r", "%code"), "")
    )
  }

  private lazy val integerComparisons = Vector(
    "OpIEqual",
    "OpINotEqual",
    "OpUGreaterThan",
    "OpUGreaterThanEqual",
    "OpULessThan",
    "OpULessThanEqual",
    "OpSGreaterThan",
    "OpSGreaterThanEqual",
    "OpSLessThan",
    "OpSLessThanEqual"
  )
  private lazy val floatComparisons = Vector(
    "OpFOrdEqual",
    "OpFUnordEqual",
    "OpFOrdNotEqual",
    "OpFUnordNotEqual",
    "OpFOrdLessThan",
    "OpFUnordLessThan",
    "OpFOrdGreaterThan",
    "OpFUnordGreaterThan",
    "OpFOrdLessThanEqual",
    "OpFUnordLessThanEqual",
    "OpFOrdGreaterThanEqual",
    "OpFUnordGreaterThanEqual"
  )

  private lazy val logicalBinaries = Vector("OpLogicalEqual", "OpLogicalNotEqual", "OpLogicalOr", "OpLogicalAnd")

  private lazy val relationalWitnesses: Map[String, Witness] =
    (integerComparisons.map(opcode =>
      opcode -> Witness(l2Head, opcode, Vector("%bvec4", "%r", "%ivec", "%ivec"), functionTail)
    ) ++
      floatComparisons.map(opcode =>
        opcode -> Witness(l2Head, opcode, Vector("%bvec4", "%r", "%vec", "%vec"), functionTail)
      ) ++
      logicalBinaries.map(opcode =>
        opcode -> Witness(l2Head, opcode, Vector("%bvec4", "%r", "%bval", "%bval"), functionTail)
      ) ++
      Map(
        "OpLogicalNot"    -> Witness(l2Head, "OpLogicalNot", Vector("%bvec4", "%r", "%bval"), functionTail),
        "OpAny"           -> Witness(l2Head, "OpAny", Vector("%bool", "%r", "%bval"), functionTail),
        "OpAll"           -> Witness(l2Head, "OpAll", Vector("%bool", "%r", "%bval"), functionTail),
        "OpIsNan"         -> Witness(l2Head, "OpIsNan", Vector("%bvec4", "%r", "%vec"), functionTail),
        "OpIsInf"         -> Witness(l2Head, "OpIsInf", Vector("%bvec4", "%r", "%vec"), functionTail),
        "OpIsFinite"      -> Witness(l2Head, "OpIsFinite", Vector("%bvec4", "%r", "%vec"), functionTail),
        "OpIsNormal"      -> Witness(l2Head, "OpIsNormal", Vector("%bvec4", "%r", "%vec"), functionTail),
        "OpSignBitSet"    -> Witness(l2Head, "OpSignBitSet", Vector("%bvec4", "%r", "%vec"), functionTail),
        "OpSelect"        -> Witness(l2Head, "OpSelect", Vector("%int", "%r", "%yes", "%one", "%one"), functionTail),
        "OpLessOrGreater" ->
          Witness(l2Head, "OpLessOrGreater", Vector("%bvec4", "%r", "%vec", "%vec"), functionTail),
        "OpOrdered"   -> Witness(l2Head, "OpOrdered", Vector("%bvec4", "%r", "%vec", "%vec"), functionTail),
        "OpUnordered" -> Witness(l2Head, "OpUnordered", Vector("%bvec4", "%r", "%vec", "%vec"), functionTail)
      )).toMap

  private lazy val bitWitnesses: Map[String, Witness] =
    (Vector("OpBitwiseAnd", "OpBitwiseOr", "OpBitwiseXor").map(opcode =>
      opcode -> Witness(l2Head, opcode, Vector("%int", "%r", "%one", "%one"), functionTail)
    ) ++
      Vector("OpShiftLeftLogical", "OpShiftRightLogical", "OpShiftRightArithmetic").map(opcode =>
        opcode -> Witness(l2Head, opcode, Vector("%int", "%r", "%one", "%one"), functionTail)
      ) ++
      Map(
        "OpNot"            -> Witness(l2Head, "OpNot", Vector("%int", "%r", "%one"), functionTail),
        "OpBitCount"       -> Witness(l2Head, "OpBitCount", Vector("%int", "%r", "%one"), functionTail),
        "OpBitReverse"     -> Witness(l2Head, "OpBitReverse", Vector("%int", "%r", "%one"), functionTail),
        "OpBitFieldInsert" ->
          Witness(l2Head, "OpBitFieldInsert", Vector("%int", "%r", "%one", "%one", "%one", "%one"), functionTail),
        "OpBitFieldSExtract" ->
          Witness(l2Head, "OpBitFieldSExtract", Vector("%int", "%r", "%one", "%one", "%one"), functionTail),
        "OpBitFieldUExtract" ->
          Witness(l2Head, "OpBitFieldUExtract", Vector("%int", "%r", "%one", "%one", "%one"), functionTail)
      )).toMap

  private val bitCases: Vector[Case] =
    Vector("OpBitwiseAnd", "OpBitwiseOr", "OpBitwiseXor").flatMap { opcode =>
      Vector(
        Case(opcode, Vector(2 -> "%fval"), Vector(s"$opcode.Operand1")),
        Case(opcode, Vector(3 -> "%fval"), Vector(s"$opcode.Operand2"))
      )
    } ++
      Vector("OpShiftLeftLogical", "OpShiftRightLogical", "OpShiftRightArithmetic").flatMap { opcode =>
        Vector(
          Case(opcode, Vector(2 -> "%fval"), Vector(s"$opcode.Base")),
          Case(opcode, Vector(3 -> "%fval"), Vector(s"$opcode.Shift"))
        )
      } ++
      Vector(
        Case("OpNot", Vector(2 -> "%fval"), Vector("OpNot.Operand")),
        Case("OpBitCount", Vector(2 -> "%fval"), Vector("OpBitCount.Base")),
        Case("OpBitReverse", Vector(2 -> "%fval"), Vector("OpBitReverse.Base")),
        Case("OpBitFieldInsert", Vector(2 -> "%fval"), Vector("OpBitFieldInsert.Base")),
        Case("OpBitFieldInsert", Vector(3 -> "%fval"), Vector("OpBitFieldInsert.Insert")),
        Case("OpBitFieldInsert", Vector(4 -> "%fval"), Vector("OpBitFieldInsert.Offset")),
        Case("OpBitFieldInsert", Vector(5 -> "%fval"), Vector("OpBitFieldInsert.Count")),
        Case("OpBitFieldSExtract", Vector(2 -> "%fval"), Vector("OpBitFieldSExtract.Base")),
        Case("OpBitFieldSExtract", Vector(3 -> "%fval"), Vector("OpBitFieldSExtract.Offset")),
        Case("OpBitFieldSExtract", Vector(4 -> "%fval"), Vector("OpBitFieldSExtract.Count")),
        Case("OpBitFieldUExtract", Vector(2 -> "%fval"), Vector("OpBitFieldUExtract.Base")),
        Case("OpBitFieldUExtract", Vector(3 -> "%fval"), Vector("OpBitFieldUExtract.Offset")),
        Case("OpBitFieldUExtract", Vector(4 -> "%fval"), Vector("OpBitFieldUExtract.Count"))
      )

  private val bitExtraCases: Vector[Case] =
    Vector("OpBitwiseAnd", "OpBitwiseOr", "OpBitwiseXor").flatMap { opcode =>
      Vector(
        Case(opcode, Vector(2 -> "%lone"), Vector(s"$opcode.Operand1")),
        Case(opcode, Vector(3 -> "%lone"), Vector(s"$opcode.Operand2")),
        Case(opcode, Vector(2 -> "%ivec"), Vector(s"$opcode.Operand1")),
        Case(opcode, Vector(3 -> "%ivec"), Vector(s"$opcode.Operand2"))
      )
    } ++ Vector("OpShiftLeftLogical", "OpShiftRightLogical", "OpShiftRightArithmetic").flatMap { opcode =>
      Vector(
        Case(opcode, Vector(2 -> "%lone"), Vector(s"$opcode.Base")),
        Case(opcode, Vector(2 -> "%ivec"), Vector(s"$opcode.Base", s"$opcode.Shift")),
        Case(opcode, Vector(3 -> "%ivec"), Vector(s"$opcode.Shift"))
      )
    } ++ Vector(
      Case("OpNot", Vector(2 -> "%lone"), Vector("OpNot.Operand")),
      Case("OpNot", Vector(2 -> "%ivec"), Vector("OpNot.Operand")),
      Case("OpBitCount", Vector(2 -> "%ivec"), Vector("OpBitCount.Base"))
    )

  private val relationalCases: Vector[Case] =
    integerComparisons.flatMap { opcode =>
      Vector(
        Case(opcode, Vector(0 -> "%vec4"), Vector(s"$opcode.IdResultType")),
        Case(opcode, Vector(2 -> "%fval"), Vector(s"$opcode.Operand1", s"$opcode.Operand2")),
        Case(opcode, Vector(3 -> "%fval"), Vector(s"$opcode.Operand2"))
      )
    } ++ floatComparisons.flatMap { opcode =>
      Vector(
        Case(opcode, Vector(0 -> "%vec4"), Vector(s"$opcode.IdResultType")),
        Case(opcode, Vector(2 -> "%one"), Vector(s"$opcode.Operand1", s"$opcode.Operand2")),
        Case(opcode, Vector(3 -> "%one"), Vector(s"$opcode.Operand2"))
      )
    } ++ logicalBinaries.flatMap { opcode =>
      Vector(
        Case(
          opcode,
          Vector(0 -> "%int"),
          Vector(s"$opcode.IdResultType", s"$opcode.Operand1", s"$opcode.Operand2")
        ),
        Case(opcode, Vector(2 -> "%one"), Vector(s"$opcode.Operand1")),
        Case(opcode, Vector(3 -> "%one"), Vector(s"$opcode.Operand2"))
      )
    } ++ integerComparisons.flatMap { opcode =>
      Vector(
        Case(opcode, Vector(0 -> "%bool", 2 -> "%one", 3 -> "%sone"), Vector.empty),
        Case(opcode, Vector(2 -> "%ivec", 3 -> "%svec"), Vector.empty),
        Case(opcode, Vector(3 -> "%lvec4val"), Vector(s"$opcode.Operand2")),
        Case(opcode, Vector(3 -> "%ivec2val"), Vector(s"$opcode.Operand2"))
      )
    } ++ Vector(
      Case("OpLogicalNot", Vector(0 -> "%int"), Vector("OpLogicalNot.IdResultType", "OpLogicalNot.Operand")),
      Case("OpLogicalNot", Vector(2 -> "%one"), Vector("OpLogicalNot.Operand")),
      Case("OpAny", Vector(0 -> "%bvec4"), Vector("OpAny.IdResultType")),
      Case("OpAny", Vector(2 -> "%one"), Vector("OpAny.Vector")),
      Case("OpAll", Vector(0 -> "%bvec4"), Vector("OpAll.IdResultType")),
      Case("OpAll", Vector(2 -> "%one"), Vector("OpAll.Vector")),
      Case("OpIsNan", Vector(0 -> "%vec4"), Vector("OpIsNan.IdResultType")),
      Case("OpIsNan", Vector(2 -> "%one"), Vector("OpIsNan.x")),
      Case("OpIsInf", Vector(0 -> "%vec4"), Vector("OpIsInf.IdResultType")),
      Case("OpIsInf", Vector(2 -> "%one"), Vector("OpIsInf.x")),
      Case("OpIsFinite", Vector(2 -> "%one"), Vector("OpIsFinite.x")),
      Case("OpIsNormal", Vector(2 -> "%one"), Vector("OpIsNormal.x")),
      Case("OpSignBitSet", Vector(2 -> "%one"), Vector("OpSignBitSet.x")),
      Case("OpSelect", Vector(3 -> "%fval"), Vector("OpSelect.Object1")),
      Case("OpSelect", Vector(4 -> "%fval"), Vector("OpSelect.Object2")),
      Case("OpSelect", Vector(2 -> "%one"), Vector("OpSelect.Condition")),
      Case("OpSelect", Vector(2 -> "%bval"), Vector("OpSelect.Condition")),
      Case("OpLessOrGreater", Vector(2 -> "%one", 3 -> "%one"), Vector("OpLessOrGreater.x")),
      Case("OpLessOrGreater", Vector(3 -> "%one"), Vector("OpLessOrGreater.y")),
      Case("OpOrdered", Vector(2 -> "%one", 3 -> "%one"), Vector("OpOrdered.x")),
      Case("OpOrdered", Vector(3 -> "%one"), Vector("OpOrdered.y")),
      Case("OpUnordered", Vector(2 -> "%one", 3 -> "%one"), Vector("OpUnordered.x")),
      Case("OpUnordered", Vector(3 -> "%one"), Vector("OpUnordered.y"))
    )

  private val compositeCases: Vector[Case] = Vector(
    Case("OpCompositeConstruct", Vector(2 -> "%fval"), Vector("OpCompositeConstruct.Constituents.Type")),
    Case(
      "OpCompositeConstruct",
      Vector(0 -> "%struct3"),
      Vector("OpCompositeConstruct.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpCompositeConstructCount"
    ),
    Case(
      "OpCompositeConstruct",
      Vector(2 -> "%vec3val", 3 -> "%vec3val"),
      Vector("OpCompositeConstruct.Constituents.Components"),
      Validation.Environment.VulkanCompute,
      "OpCompositeConstructVector"
    ),
    Case(
      "OpCompositeExtract",
      Vector(2 -> "%one"),
      Vector("OpCompositeExtract.Composite.Type", "OpCompositeExtract.Indexes.Bounds")
    ),
    Case(
      "OpCompositeInsert",
      Vector(3 -> "%one"),
      Vector(
        "OpCompositeInsert.Composite.Type",
        "OpCompositeInsert.IdResultType.Same",
        "OpCompositeInsert.Indexes.Bounds"
      )
    ),
    Case("OpCopyObject", Vector(2 -> "%fval"), Vector("OpCopyObject.Operand.Same")),
    Case(
      "OpCopyObject",
      Vector(0 -> "%void"),
      Vector("OpCopyObject.IdResultType.NotVoid", "OpCopyObject.Operand.Same")
    ),
    Case("OpCopyLogical", Vector(0 -> "%struct"), Vector("OpCopyLogical.IdResultType.NotSame")),
    Case("OpCopyLogical", Vector(0 -> "%logicalC"), Vector("OpCopyLogical.Operand.Logical")),
    Case("OpVectorExtractDynamic", Vector(0 -> "%vec4"), Vector("OpVectorExtractDynamic.IdResultType.Type")),
    Case(
      "OpVectorInsertDynamic",
      Vector(0 -> "%int"),
      Vector("OpVectorInsertDynamic.IdResultType.Type", "OpVectorInsertDynamic.Vector.Same")
    ),
    Case("OpVectorInsertDynamic", Vector(2 -> "%ivec"), Vector("OpVectorInsertDynamic.Vector.Same")),
    Case("OpVectorInsertDynamic", Vector(3 -> "%one"), Vector("OpVectorInsertDynamic.Component.Component")),
    Case("OpVectorInsertDynamic", Vector(4 -> "%fval"), Vector("OpVectorInsertDynamic.Index.Type"))
  )

  private def pointerComparisonCases(opcode: String): Vector[Case] = Vector(
    Case(opcode, Vector(0 -> "%int"), Vector(s"$opcode.IdResultType.Type")),
    Case(opcode, Vector(2 -> "%fvar"), Vector(s"$opcode.Operand1.Type", s"$opcode.Operand2.Type")),
    Case(
      opcode,
      Vector(2 -> "%wgvar"),
      Vector(
        s"$opcode.Operand1.Storage",
        s"$opcode.Operand1.Type",
        s"$opcode.Operand2.Storage",
        s"$opcode.Operand2.Type"
      )
    ),
    Case(opcode, Vector(3 -> "%fvar"), Vector(s"$opcode.Operand1.Type", s"$opcode.Operand2.Type")),
    Case(
      opcode,
      Vector(3 -> "%wgvar"),
      Vector(
        s"$opcode.Operand1.Storage",
        s"$opcode.Operand1.Type",
        s"$opcode.Operand2.Storage",
        s"$opcode.Operand2.Type"
      )
    )
  )

  private val memoryCases: Vector[Case] = Vector(
    Case("OpStore", Vector(1 -> "%fval"), Vector("OpStore.Object.Pointee", "OpStore.Pointer.Pointee")),
    Case(
      "OpVariable",
      Vector(3 -> "%undefInt"),
      Vector("OpVariable.Initializer.Class"),
      Validation.Environment.VulkanCompute,
      "OpVariableUndefInitializer"
    ),
    Case(
      "OpCopyMemory",
      Vector(2 -> "MakePointerVisible|NonPrivatePointer %scope"),
      Vector("OpCopyMemory.MemoryOperands.TargetMask"),
      Validation.Environment.VulkanCompute,
      "OpCopyMemoryMasks"
    ),
    Case(
      "OpCopyMemory",
      Vector(3 -> "MakePointerAvailable|NonPrivatePointer %scope"),
      Vector("OpCopyMemory.MemoryOperands.SourceMask"),
      Validation.Environment.VulkanCompute,
      "OpCopyMemoryMasks"
    ),
    Case(
      "OpCopyMemorySized",
      Vector(3 -> "MakePointerVisible|NonPrivatePointer %scope"),
      Vector("OpCopyMemorySized.MemoryOperands.TargetMask"),
      Validation.Environment.VulkanCompute,
      "OpCopyMemorySizedMasks"
    ),
    Case(
      "OpCopyMemorySized",
      Vector(4 -> "MakePointerAvailable|NonPrivatePointer %scope"),
      Vector("OpCopyMemorySized.MemoryOperands.SourceMask"),
      Validation.Environment.VulkanCompute,
      "OpCopyMemorySizedMasks"
    ),
    Case("OpCopyMemorySized", Vector(0 -> "%one"), Vector("OpCopyMemorySized.Target.Pointer")),
    Case("OpCopyMemorySized", Vector(1 -> "%one"), Vector("OpCopyMemorySized.Source.Pointer")),
    Case(
      "OpUntypedVariableKHR",
      Vector(3 -> "%one"),
      Vector("OpUntypedVariableKHR.DataType.Type", "OpUntypedVariableKHR.Initializer.Type"),
      Validation.Environment.VulkanCompute,
      "OpUntypedVariableInit"
    ),
    Case(
      "OpUntypedVariableKHR",
      Vector(0 -> "%uptr", 2 -> "Function"),
      Vector("OpUntypedVariableKHR.StorageClass.DataType"),
      Validation.Environment.VulkanCompute,
      "OpUntypedVariableNoType"
    ),
    Case(
      "OpUntypedVariableKHR",
      Vector(4 -> "%sv"),
      Vector("OpUntypedVariableKHR.Initializer.Class"),
      Validation.Environment.VulkanCompute,
      "OpUntypedVariableInit"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(2 -> "%five"),
      Vector("OpUntypedPrefetchKHR.RW.Value"),
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(3 -> "%five"),
      Vector("OpUntypedPrefetchKHR.Locality.Value"),
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(4 -> "%five"),
      Vector("OpUntypedPrefetchKHR.CacheType.Value"),
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(2 -> "%fval"),
      Vector("OpUntypedPrefetchKHR.RW.Value"),
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    )
  ) ++ pointerComparisonCases("OpPtrEqual") ++ pointerComparisonCases("OpPtrNotEqual")

  private val constantCases: Vector[Case] = Vector(
    Case("OpConstantComposite", Vector(2 -> "%fval"), Vector("OpConstantComposite.Constituents.Type")),
    Case(
      "OpConstantComposite",
      Vector(0 -> "%struct3"),
      Vector("OpConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeCount"
    ),
    Case(
      "OpConstantComposite",
      Vector(2 -> "%param"),
      Vector("OpConstantComposite.Constituents.Class"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeClass"
    ),
    Case("OpSpecConstantComposite", Vector(2 -> "%fval"), Vector("OpSpecConstantComposite.Constituents.Type")),
    Case(
      "OpSpecConstantComposite",
      Vector(0 -> "%struct3"),
      Vector("OpSpecConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpSpecConstantCompositeCount"
    ),
    Case(
      "OpSpecConstantComposite",
      Vector(2 -> "%param"),
      Vector("OpSpecConstantComposite.Constituents.Class"),
      Validation.Environment.VulkanCompute,
      "OpSpecConstantCompositeClass"
    )
  )

  private val controlFlowCases: Vector[Case] = Vector(
    Case("OpLoopMerge", Vector(2 -> "Unroll|DontUnroll"), Vector("OpLoopMerge.LoopControl.Unroll")),
    Case("OpLoopMerge", Vector(2 -> "DontUnroll|PeelCount 2"), Vector("OpLoopMerge.LoopControl.Peel")),
    Case("OpLoopMerge", Vector(2 -> "DontUnroll|PartialCount 2"), Vector("OpLoopMerge.LoopControl.Partial")),
    Case("OpPhi", Vector(2 -> "%fval"), Vector("OpPhi.Variable.Type")),
    Case("OpReturnValue", Vector(0 -> "%undefVoid"), Vector("OpReturnValue.Value.NotVoid")),
    Case(
      "OpSwitch",
      Vector(2 -> "0 %one"),
      Vector("OpSwitch.Target.Label"),
      Validation.Environment.VulkanCompute,
      "OpSwitchTarget"
    )
  )

  private val functionCases: Vector[Case] = Vector(
    Case(
      "OpFunctionCall",
      Vector(3 -> "%fval"),
      Vector("OpFunctionCall.Argument.Type"),
      Validation.Environment.VulkanCompute,
      "OpFunctionCallArgument"
    )
  )

  private val constantExtraCases: Vector[Case] = Vector(
    Case(
      "OpConstantComposite",
      Vector(0 -> "%arr3"),
      Vector("OpConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeArray"
    ),
    Case(
      "OpConstantComposite",
      Vector(0 -> "%mat3"),
      Vector("OpConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeMatrix"
    ),
    Case(
      "OpConstantComposite",
      Vector(0 -> "%struct3"),
      Vector("OpConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeStruct"
    ),
    Case(
      "OpConstantComposite",
      Vector(0 -> "%vec4"),
      Vector("OpConstantComposite.Constituents.Count"),
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeVector"
    ),
    Case(
      "OpConstantComposite",
      Vector.empty,
      Vector.empty,
      Validation.Environment.VulkanCompute,
      "OpConstantCompositeArraySpec"
    )
  )

  private val unknownCases: Vector[Case] = Vector(
    Case(
      "OpUntypedPrefetchKHR",
      Vector(2 -> "%nullInt"),
      Vector.empty,
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(2 -> "%specOne"),
      Vector.empty,
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpUntypedPrefetchKHR",
      Vector(2 -> "%undefInt"),
      Vector("OpUntypedPrefetchKHR.RW.Value"),
      Validation.Environment.VulkanCompute,
      "OpUntypedPrefetchFull"
    ),
    Case(
      "OpVariable",
      Vector(3 -> "%param"),
      Vector("OpVariable.Initializer.Class"),
      Validation.Environment.VulkanCompute,
      "OpVariableParameter"
    ),
    Case("OpPtrEqual", Vector(2 -> "%entry"), Vector.empty)
  )

  private lazy val cases: Vector[Case] = Vector(
    Case("OpIAdd", Vector(0 -> "%one"), Vector("IdResultType", "OpIAdd.IdResultType")),
    Case("OpControlBarrier", Vector(0 -> "%notscope"), Vector("IdScope")),
    Case("OpMemoryBarrier", Vector(1 -> "%unknown_sem"), Vector("IdMemorySemantics")),
    Case("OpTypeVector", Vector(1 -> "%ptr"), Vector("OpTypeVector.ComponentType")),
    Case("OpTypeVector", Vector(2 -> "17"), Vector("OpTypeVector.ComponentCount")),
    Case("OpTypeMatrix", Vector(1 -> "%void"), Vector("OpTypeMatrix.ColumnType")),
    Case("OpTypeMatrix", Vector(2 -> "5"), Vector("OpTypeMatrix.ColumnCount")),
    Case("OpTypeInt", Vector(1 -> "7"), Vector("OpTypeInt.Width")),
    Case("OpTypeInt", Vector(2 -> "2"), Vector("OpTypeInt.Signedness")),
    Case("OpTypeFloat", Vector(1 -> "65"), Vector("OpTypeFloat.Width")),
    Case("OpTypePointer", Vector(2 -> "%one"), Vector("OpTypePointer.Type")),
    Case("OpTypeArray", Vector(1 -> "%one"), Vector("OpTypeArray.ElementType")),
    Case("OpTypeFunction", Vector(1 -> "%one"), Vector("OpTypeFunction.ReturnType")),
    Case("OpTypeImage", Vector(1 -> "%bool"), Vector("OpTypeImage.SampledType")),
    Case("OpTypeImage", Vector(3 -> "3"), Vector("OpTypeImage.Depth")),
    Case("OpTypeImage", Vector(4 -> "2"), Vector("OpTypeImage.Arrayed")),
    Case("OpTypeImage", Vector(5 -> "2"), Vector("OpTypeImage.MS")),
    Case("OpTypeImage", Vector(6 -> "3"), Vector("OpTypeImage.Sampled")),
    Case("OpFunction", Vector(3 -> "%int"), Vector("OpFunction.FunctionType")),
    Case("OpFunctionCall", Vector(2 -> "%one"), Vector("OpFunctionCall.Function")),
    Case("OpBranch", Vector(0 -> "%one"), Vector("OpBranch.TargetLabel")),
    Case("OpBranchConditional", Vector(0 -> "%one"), Vector("OpBranchConditional.Condition")),
    Case("OpBranchConditional", Vector(1 -> "%one"), Vector("OpBranchConditional.TrueLabel")),
    Case("OpBranchConditional", Vector(2 -> "%one"), Vector("OpBranchConditional.FalseLabel")),
    Case("OpSwitch", Vector(0 -> "%fval"), Vector("OpSwitch.Selector")),
    Case("OpSwitch", Vector(1 -> "%one"), Vector("OpSwitch.Default")),
    Case("OpSelectionMerge", Vector(0 -> "%one"), Vector("OpSelectionMerge.MergeBlock")),
    Case("OpLoopMerge", Vector(0 -> "%one"), Vector("OpLoopMerge.MergeBlock")),
    Case("OpLoopMerge", Vector(1 -> "%one"), Vector("OpLoopMerge.ContinueTarget")),
    Case("OpLoad", Vector(2 -> "%one"), Vector("OpLoad.Pointer")),
    Case("OpStore", Vector(0 -> "%one"), Vector("OpStore.Pointer")),
    Case("OpCopyMemory", Vector(0 -> "%one"), Vector("OpCopyMemory.Target")),
    Case("OpCopyMemory", Vector(1 -> "%one"), Vector("OpCopyMemory.Source")),
    Case("OpVariable", Vector(0 -> "%int"), Vector("OpVariable.IdResultType")),
    Case("OpAccessChain", Vector(2 -> "%one"), Vector("OpAccessChain.Base")),
    Case("OpAccessChain", Vector(3 -> "%fval"), Vector("OpAccessChain.Indexes")),
    Case("OpInBoundsAccessChain", Vector(2 -> "%one"), Vector("OpInBoundsAccessChain.Base")),
    Case("OpInBoundsAccessChain", Vector(3 -> "%fval"), Vector("OpInBoundsAccessChain.Indexes")),
    Case("OpPtrAccessChain", Vector(2 -> "%one"), Vector("OpPtrAccessChain.Base")),
    Case("OpPtrAccessChain", Vector(3 -> "%fval"), Vector("OpPtrAccessChain.Element")),
    Case("OpPtrAccessChain", Vector(4 -> "%fval"), Vector("OpPtrAccessChain.Indexes")),
    Case("OpInBoundsPtrAccessChain", Vector(2 -> "%one"), Vector("OpInBoundsPtrAccessChain.Base")),
    Case("OpInBoundsPtrAccessChain", Vector(3 -> "%fval"), Vector("OpInBoundsPtrAccessChain.Element")),
    Case("OpAtomicLoad", Vector(2 -> "%one"), Vector("OpAtomicLoad.Pointer")),
    Case("OpAtomicStore", Vector(0 -> "%one"), Vector("OpAtomicStore.Pointer")),
    Case("OpAtomicExchange", Vector(2 -> "%one"), Vector("OpAtomicExchange.Pointer")),
    Case("OpAtomicIAdd", Vector(2 -> "%one"), Vector("OpAtomicIAdd.Pointer")),
    Case("OpAtomicCompareExchange", Vector(2 -> "%one"), Vector("OpAtomicCompareExchange.Pointer")),
    Case("OpVectorExtractDynamic", Vector(2 -> "%one"), Vector("OpVectorExtractDynamic.Vector")),
    Case("OpVectorExtractDynamic", Vector(3 -> "%fval"), Vector("OpVectorExtractDynamic.Index")),
    Case("OpGroupAll", Vector(3 -> "%one"), Vector("OpGroupAll.Predicate")),
    Case("OpSNegate", Vector(0 -> "%float"), Vector("OpSNegate.IdResultType")),
    Case("OpSNegate", Vector(2 -> "%fval"), Vector("OpSNegate.Operand")),
    Case("OpIAdd", Vector(0 -> "%float"), Vector("OpIAdd.IdResultType")),
    Case("OpIAdd", Vector(2 -> "%fval"), Vector("OpIAdd.Operand1")),
    Case("OpIAdd", Vector(3 -> "%fval"), Vector("OpIAdd.Operand2")),
    Case("OpISub", Vector(0 -> "%float"), Vector("OpISub.IdResultType")),
    Case("OpISub", Vector(2 -> "%fval"), Vector("OpISub.Operand1")),
    Case("OpISub", Vector(3 -> "%fval"), Vector("OpISub.Operand2")),
    Case("OpIMul", Vector(0 -> "%float"), Vector("OpIMul.IdResultType")),
    Case("OpIMul", Vector(2 -> "%fval"), Vector("OpIMul.Operand1")),
    Case("OpIMul", Vector(3 -> "%fval"), Vector("OpIMul.Operand2")),
    Case("OpSDiv", Vector(0 -> "%float"), Vector("OpSDiv.IdResultType")),
    Case("OpSDiv", Vector(2 -> "%fval"), Vector("OpSDiv.Operand1")),
    Case("OpSDiv", Vector(3 -> "%fval"), Vector("OpSDiv.Operand2")),
    Case("OpSRem", Vector(0 -> "%float"), Vector("OpSRem.IdResultType")),
    Case("OpSRem", Vector(2 -> "%fval"), Vector("OpSRem.Operand1")),
    Case("OpSRem", Vector(3 -> "%fval"), Vector("OpSRem.Operand2")),
    Case("OpSMod", Vector(0 -> "%float"), Vector("OpSMod.IdResultType")),
    Case("OpSMod", Vector(2 -> "%fval"), Vector("OpSMod.Operand1")),
    Case("OpSMod", Vector(3 -> "%fval"), Vector("OpSMod.Operand2")),
    Case("OpUDiv", Vector(0 -> "%sint", 2 -> "%sone", 3 -> "%sone"), Vector("OpUDiv.IdResultType")),
    Case("OpUDiv", Vector(2 -> "%fval"), Vector("OpUDiv.Operand1")),
    Case("OpUDiv", Vector(3 -> "%fval"), Vector("OpUDiv.Operand2")),
    Case("OpUMod", Vector(0 -> "%sint", 2 -> "%sone", 3 -> "%sone"), Vector("OpUMod.IdResultType")),
    Case("OpUMod", Vector(2 -> "%fval"), Vector("OpUMod.Operand1")),
    Case("OpUMod", Vector(3 -> "%fval"), Vector("OpUMod.Operand2")),
    Case("OpFNegate", Vector(0 -> "%int", 2 -> "%one"), Vector("OpFNegate.IdResultType")),
    Case("OpFNegate", Vector(2 -> "%one"), Vector("OpFNegate.Operand")),
    Case("OpFAdd", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFAdd.IdResultType")),
    Case("OpFAdd", Vector(2 -> "%one"), Vector("OpFAdd.Operand1")),
    Case("OpFAdd", Vector(3 -> "%one"), Vector("OpFAdd.Operand2")),
    Case("OpFSub", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFSub.IdResultType")),
    Case("OpFSub", Vector(2 -> "%one"), Vector("OpFSub.Operand1")),
    Case("OpFSub", Vector(3 -> "%one"), Vector("OpFSub.Operand2")),
    Case("OpFMul", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFMul.IdResultType")),
    Case("OpFMul", Vector(2 -> "%one"), Vector("OpFMul.Operand1")),
    Case("OpFMul", Vector(3 -> "%one"), Vector("OpFMul.Operand2")),
    Case("OpFDiv", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFDiv.IdResultType")),
    Case("OpFDiv", Vector(2 -> "%one"), Vector("OpFDiv.Operand1")),
    Case("OpFDiv", Vector(3 -> "%one"), Vector("OpFDiv.Operand2")),
    Case("OpFRem", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFRem.IdResultType")),
    Case("OpFRem", Vector(2 -> "%one"), Vector("OpFRem.Operand1")),
    Case("OpFRem", Vector(3 -> "%one"), Vector("OpFRem.Operand2")),
    Case("OpFMod", Vector(0 -> "%int", 2 -> "%one", 3 -> "%one"), Vector("OpFMod.IdResultType")),
    Case("OpFMod", Vector(2 -> "%one"), Vector("OpFMod.Operand1")),
    Case("OpFMod", Vector(3 -> "%one"), Vector("OpFMod.Operand2")),
    Case("OpConvertFToU", Vector(0 -> "%sint"), Vector("OpConvertFToU.IdResultType")),
    Case("OpConvertFToU", Vector(2 -> "%one"), Vector("OpConvertFToU.FloatValue")),
    Case("OpConvertFToS", Vector(0 -> "%float"), Vector("OpConvertFToS.IdResultType")),
    Case("OpConvertFToS", Vector(2 -> "%one"), Vector("OpConvertFToS.FloatValue")),
    Case("OpConvertSToF", Vector(0 -> "%int"), Vector("OpConvertSToF.IdResultType")),
    Case("OpConvertSToF", Vector(2 -> "%fval"), Vector("OpConvertSToF.SignedValue")),
    Case("OpConvertUToF", Vector(0 -> "%int"), Vector("OpConvertUToF.IdResultType")),
    Case("OpConvertUToF", Vector(2 -> "%fval"), Vector("OpConvertUToF.UnsignedValue")),
    Case("OpSatConvertSToU", Vector(0 -> "%float"), Vector("OpSatConvertSToU.IdResultType")),
    Case("OpSatConvertSToU", Vector(2 -> "%fval"), Vector("OpSatConvertSToU.SignedValue")),
    Case("OpSatConvertUToS", Vector(0 -> "%float"), Vector("OpSatConvertUToS.IdResultType")),
    Case("OpSatConvertUToS", Vector(2 -> "%fval"), Vector("OpSatConvertUToS.UnsignedValue")),
    Case("OpUConvert", Vector(0 -> "%sint"), Vector("OpUConvert.IdResultType")),
    Case("OpUConvert", Vector(2 -> "%one"), Vector("OpUConvert.UnsignedValue")),
    Case("OpSConvert", Vector(0 -> "%float"), Vector("OpSConvert.IdResultType")),
    Case("OpSConvert", Vector(2 -> "%one"), Vector("OpSConvert.SignedValue")),
    Case("OpFConvert", Vector(0 -> "%int"), Vector("OpFConvert.IdResultType")),
    Case("OpFConvert", Vector(2 -> "%fval"), Vector("OpFConvert.FloatValue")),
    Case("OpQuantizeToF16", Vector(0 -> "%double", 2 -> "%dval"), Vector("OpQuantizeToF16.IdResultType")),
    Case("OpQuantizeToF16", Vector(2 -> "%one"), Vector("OpQuantizeToF16.Value")),
    Case("OpQuantizeToF16", Vector(0 -> "%bf32", 2 -> "%bf32val"), Vector("OpQuantizeToF16.IdResultType")),
    Case(
      "OpVectorTimesScalar",
      Vector(0 -> "%ivec4", 2 -> "%ivec", 3 -> "%one"),
      Vector("OpVectorTimesScalar.IdResultType")
    ),
    Case("OpVectorTimesScalar", Vector(2 -> "%ivec"), Vector("OpVectorTimesScalar.Vector")),
    Case("OpVectorTimesScalar", Vector(3 -> "%one"), Vector("OpVectorTimesScalar.Scalar")),
    Case("OpMatrixTimesScalar", Vector(0 -> "%vec4", 2 -> "%vec"), Vector("OpMatrixTimesScalar.IdResultType")),
    Case("OpMatrixTimesScalar", Vector(2 -> "%vec"), Vector("OpMatrixTimesScalar.Matrix")),
    Case("OpMatrixTimesScalar", Vector(3 -> "%one"), Vector("OpMatrixTimesScalar.Scalar")),
    Case("OpVectorTimesMatrix", Vector(0 -> "%struct2"), Vector("OpVectorTimesMatrix.IdResultType")),
    Case("OpVectorTimesMatrix", Vector(2 -> "%one"), Vector("OpVectorTimesMatrix.Vector")),
    Case(
      "OpVectorTimesMatrix",
      Vector(3 -> "%vec"),
      Vector("OpVectorTimesMatrix.Matrix", "OpVectorTimesMatrix.Vector")
    ),
    Case("OpVectorTimesMatrix", Vector(3 -> "%mat4i"), Vector("OpVectorTimesMatrix.Matrix")),
    Case(
      "OpMatrixTimesVector",
      Vector(0 -> "%float"),
      Vector("OpMatrixTimesVector.IdResultType", "OpMatrixTimesVector.Matrix")
    ),
    Case("OpMatrixTimesVector", Vector(2 -> "%mat3val", 3 -> "%vec3val"), Vector("OpMatrixTimesVector.Matrix")),
    Case("OpMatrixTimesVector", Vector(3 -> "%vec3val"), Vector("OpMatrixTimesVector.Vector")),
    Case("OpMatrixTimesMatrix", Vector(0 -> "%struct2"), Vector("OpMatrixTimesMatrix.IdResultType")),
    Case("OpMatrixTimesMatrix", Vector(2 -> "%vec"), Vector("OpMatrixTimesMatrix.LeftMatrix")),
    Case("OpMatrixTimesMatrix", Vector(3 -> "%vec"), Vector("OpMatrixTimesMatrix.RightMatrix")),
    Case("OpOuterProduct", Vector(0 -> "%struct2", 2 -> "%one"), Vector("OpOuterProduct.IdResultType")),
    Case("OpOuterProduct", Vector(2 -> "%ivec"), Vector("OpOuterProduct.Vector1")),
    Case("OpOuterProduct", Vector(3 -> "%ivec"), Vector("OpOuterProduct.Vector2")),
    Case("OpDot", Vector(0 -> "%int"), Vector("OpDot.IdResultType", "OpDot.Vector1")),
    Case("OpDot", Vector(2 -> "%ivec"), Vector("OpDot.Vector1")),
    Case("OpDot", Vector(3 -> "%ivec"), Vector("OpDot.Vector1", "OpDot.Vector2")),
    Case("OpIAddCarry", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpIAddCarry.IdResultType")),
    Case("OpIAddCarry", Vector(2 -> "%fval"), Vector("OpIAddCarry.Operand1")),
    Case("OpIAddCarry", Vector(3 -> "%fval"), Vector("OpIAddCarry.Operand2")),
    Case("OpISubBorrow", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpISubBorrow.IdResultType")),
    Case("OpISubBorrow", Vector(2 -> "%fval"), Vector("OpISubBorrow.Operand1")),
    Case("OpISubBorrow", Vector(3 -> "%fval"), Vector("OpISubBorrow.Operand2")),
    Case("OpUMulExtended", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpUMulExtended.IdResultType")),
    Case("OpUMulExtended", Vector(2 -> "%fval"), Vector("OpUMulExtended.Operand1")),
    Case("OpUMulExtended", Vector(3 -> "%fval"), Vector("OpUMulExtended.Operand2")),
    Case("OpSMulExtended", Vector(0 -> "%struct2f", 2 -> "%fval", 3 -> "%fval"), Vector("OpSMulExtended.IdResultType")),
    Case("OpSMulExtended", Vector(2 -> "%fval"), Vector("OpSMulExtended.Operand1")),
    Case("OpSMulExtended", Vector(3 -> "%fval"), Vector("OpSMulExtended.Operand2")),
    Case("OpSDot", Vector(0 -> "%ivec4"), Vector("OpSDot.IdResultType")),
    Case("OpSDot", Vector(2 -> "%vec"), Vector("OpSDot.Vector1")),
    Case("OpSDot", Vector(3 -> "%vec"), Vector("OpSDot.Vector1", "OpSDot.Vector2")),
    Case("OpSDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSDot.IdResultType")),
    Case("OpSDot", Vector.empty, Vector.empty, "OpSDotPacked"),
    Case("OpUDot", Vector(0 -> "%sint"), Vector("OpUDot.IdResultType")),
    Case("OpUDot", Vector(2 -> "%vec"), Vector("OpUDot.Vector1")),
    Case("OpUDot", Vector(3 -> "%vec"), Vector("OpUDot.Vector1", "OpUDot.Vector2")),
    Case("OpUDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpUDot.IdResultType")),
    Case("OpSUDot", Vector(0 -> "%ivec4"), Vector("OpSUDot.IdResultType")),
    Case("OpSUDot", Vector(2 -> "%ivec2val"), Vector("OpSUDot.Vector1")),
    Case("OpSUDot", Vector(0 -> "%long", 2 -> "%lvec4val"), Vector("OpSUDot.Vector1")),
    Case("OpSUDot", Vector(3 -> "%vec"), Vector("OpSUDot.Vector2")),
    Case("OpSUDot", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSUDot.IdResultType")),
    Case("OpSDotAccSat", Vector(0 -> "%ivec4", 4 -> "%ivec"), Vector("OpSDotAccSat.IdResultType")),
    Case("OpSDotAccSat", Vector(2 -> "%vec"), Vector("OpSDotAccSat.Vector1")),
    Case("OpSDotAccSat", Vector(3 -> "%vec"), Vector("OpSDotAccSat.Vector1", "OpSDotAccSat.Vector2")),
    Case("OpSDotAccSat", Vector(4 -> "%fval"), Vector("OpSDotAccSat.Accumulator")),
    Case("OpSDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSDotAccSat.IdResultType")),
    Case("OpUDotAccSat", Vector(0 -> "%sint", 4 -> "%sone"), Vector("OpUDotAccSat.IdResultType")),
    Case("OpUDotAccSat", Vector(2 -> "%vec"), Vector("OpUDotAccSat.Vector1")),
    Case("OpUDotAccSat", Vector(3 -> "%vec"), Vector("OpUDotAccSat.Vector1", "OpUDotAccSat.Vector2")),
    Case("OpUDotAccSat", Vector(4 -> "%fval"), Vector("OpUDotAccSat.Accumulator")),
    Case("OpUDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpUDotAccSat.IdResultType")),
    Case("OpSUDotAccSat", Vector(0 -> "%ivec4", 4 -> "%ivec"), Vector("OpSUDotAccSat.IdResultType")),
    Case("OpSUDotAccSat", Vector(2 -> "%ivec2val"), Vector("OpSUDotAccSat.Vector1")),
    Case("OpSUDotAccSat", Vector(3 -> "%vec"), Vector("OpSUDotAccSat.Vector2")),
    Case("OpSUDotAccSat", Vector(4 -> "%fval"), Vector("OpSUDotAccSat.Accumulator")),
    Case("OpSUDotAccSat", Vector(2 -> "%lvec4val", 3 -> "%lvec4val"), Vector("OpSUDotAccSat.IdResultType")),
    Case("OpConvertPtrToU", Vector(0 -> "%sint"), Vector("OpConvertPtrToU.IdResultType")),
    Case("OpConvertPtrToU", Vector(0 -> "%ivec4"), Vector("OpConvertPtrToU.IdResultType")),
    Case("OpConvertPtrToU", Vector(2 -> "%one"), Vector("OpConvertPtrToU.Pointer")),
    Case("OpConvertUToPtr", Vector(0 -> "%int"), Vector("OpConvertUToPtr.IdResultType")),
    Case("OpConvertUToPtr", Vector(2 -> "%sone"), Vector("OpConvertUToPtr.IntegerValue")),
    Case("OpConvertUToPtr", Vector(2 -> "%ivec4"), Vector("OpConvertUToPtr.IntegerValue")),
    Case("OpPtrCastToGeneric", Vector(0 -> "%ptr"), Vector("OpPtrCastToGeneric.IdResultType")),
    Case("OpPtrCastToGeneric", Vector(2 -> "%genval"), Vector("OpPtrCastToGeneric.Pointer")),
    Case("OpGenericCastToPtr", Vector(0 -> "%genptr"), Vector("OpGenericCastToPtr.IdResultType")),
    Case("OpGenericCastToPtr", Vector(2 -> "%var"), Vector("OpGenericCastToPtr.Pointer")),
    Case("OpGenericCastToPtrExplicit", Vector(0 -> "%void"), Vector("OpGenericCastToPtrExplicit.IdResultType")),
    Case("OpGenericCastToPtrExplicit", Vector(2 -> "%var"), Vector("OpGenericCastToPtrExplicit.Pointer")),
    Case(
      "OpGenericCastToPtrExplicit",
      Vector(0 -> "%ptrPrivate", 3 -> "Private"),
      Vector("OpGenericCastToPtrExplicit.Storage")
    ),
    Case(
      "OpGenericCastToPtrExplicit",
      Vector(3 -> "Workgroup"),
      Vector("OpGenericCastToPtrExplicit.IdResultType")
    ),
    Case("OpBitcast", Vector(0 -> "%void"), Vector("OpBitcast.IdResultType")),
    Case("OpBitcast", Vector(2 -> "%dval"), Vector("OpBitcast.Operand")),
    Case("OpBitcast", Vector(2 -> "%one"), Vector("OpBitcast.Operand")),
    Case("OpCompositeConstruct.IdResultType.Type", "OpCompositeConstruct", 0, "%int"),
    Case("OpCompositeExtract.IdResultType.Walk", "OpCompositeExtract", 0, "%float"),
    Case("OpCompositeExtract.Indexes.Bounds", "OpCompositeExtract", 3, "5"),
    Case("OpCompositeInsert.IdResultType.Same", "OpCompositeInsert", 0, "%float"),
    Case("OpCompositeInsert.Object.Selected", "OpCompositeInsert", 2, "%fval"),
    Case("OpCompositeInsert.Indexes.Bounds", "OpCompositeInsert", 4, "5"),
    Case("OpVectorShuffle.IdResultType.Type", "OpVectorShuffle", 0, "%int"),
    Case("OpVectorShuffle.Vector1.Component", "OpVectorShuffle", 2, "%iv2"),
    Case("OpVectorShuffle.Vector2.Component", "OpVectorShuffle", 3, "%iv2"),
    Case("OpVectorShuffle.Components.Range", "OpVectorShuffle", 4, "8 1 2 3"),
    Case("OpVectorShuffle.IdResultType.Count", "OpVectorShuffle", 0, "%vec2f"),
    Case("OpLoad.IdResultType.Fixed", "OpLoad", Vector(0 -> "%rt", 2 -> "%rtvar")),
    Case("OpLoad.Pointer.Pointee", "OpLoad", 2, "%fvar"),
    Case("OpStore", Vector(0 -> "%fvar"), Vector("OpStore.Pointer.Pointee", "OpStore.Object.Pointee")),
    Case("OpCopyMemory.Target.Pointee", "OpCopyMemory", 0, "%fvar"),
    Case("OpCopyMemory.Target.Fixed", "OpCopyMemory", Vector(0 -> "%rtvar", 1 -> "%rtvar")),
    Case("OpCopyMemory.Target.Typed", "OpCopyMemory", Vector(0 -> "%uvar", 1 -> "%uvar")),
    Case("OpCopyMemorySized.Size.Type", "OpCopyMemorySized", 2, "%fval"),
    Case("OpCopyMemorySized.Size.Constant", "OpCopyMemorySized", 2, "%zero"),
    Case("OpCopyMemorySized.Size.Constant", "OpCopyMemorySized", 2, "%minus"),
    Case("OpVariable.StorageClass.Storage", "OpVariable", 2, "Private"),
    Case("OpVariable.StorageClass.Generic", "OpVariable", Vector(0 -> "%gptr", 2 -> "Generic")),
    Case("OpVariable.Initializer.Type", "OpVariable", 3, "%fval"),
    Case("OpAccessChain.IdResultType.Type", "OpAccessChain", 0, "%int"),
    Case("OpAccessChain.IdResultType.Storage", "OpAccessChain", 0, "%pptr"),
    Case("OpAccessChain.IdResultType.Walk", "OpAccessChain", 0, "%fptr"),
    Case("OpAccessChain.Indexes.Bounds", "OpAccessChain", 3, "%zero %zero"),
    Case("OpAccessChain.Indexes.Structure", "OpAccessChain", 3, "%five"),
    Case("OpAccessChain.Indexes.Structure", "OpAccessChain", 3, "%specValue"),
    Case("OpInBoundsAccessChain.IdResultType.Type", "OpInBoundsAccessChain", 0, "%int"),
    Case("OpInBoundsAccessChain.IdResultType.Storage", "OpInBoundsAccessChain", 0, "%pptr"),
    Case("OpInBoundsAccessChain.IdResultType.Walk", "OpInBoundsAccessChain", 0, "%fptr"),
    Case("OpInBoundsAccessChain.Indexes.Bounds", "OpInBoundsAccessChain", 3, "%zero %zero"),
    Case("OpInBoundsAccessChain.Indexes.Structure", "OpInBoundsAccessChain", 3, "%five"),
    Case("OpInBoundsAccessChain.Indexes.Structure", "OpInBoundsAccessChain", 3, "%specValue"),
    Case("OpPtrAccessChain.IdResultType.Type", "OpPtrAccessChain", 0, "%int"),
    Case("OpPtrAccessChain.IdResultType.Storage", "OpPtrAccessChain", 0, "%pptr"),
    Case("OpPtrAccessChain.IdResultType.Walk", "OpPtrAccessChain", 0, "%fptr"),
    Case("OpPtrAccessChain.Indexes.Bounds", "OpPtrAccessChain", 4, "%zero %zero"),
    Case("OpPtrAccessChain.Indexes.Structure", "OpPtrAccessChain", 4, "%five"),
    Case("OpPtrAccessChain.Indexes.Structure", "OpPtrAccessChain", 4, "%specValue"),
    Case("OpInBoundsPtrAccessChain.IdResultType.Type", "OpInBoundsPtrAccessChain", 0, "%int"),
    Case("OpInBoundsPtrAccessChain.IdResultType.Storage", "OpInBoundsPtrAccessChain", 0, "%pptr"),
    Case("OpInBoundsPtrAccessChain.IdResultType.Walk", "OpInBoundsPtrAccessChain", 0, "%fptr"),
    Case("OpInBoundsPtrAccessChain.Indexes.Bounds", "OpInBoundsPtrAccessChain", 4, "%zero %zero"),
    Case("OpInBoundsPtrAccessChain.Indexes.Structure", "OpInBoundsPtrAccessChain", 4, "%five"),
    Case("OpInBoundsPtrAccessChain.Indexes.Structure", "OpInBoundsPtrAccessChain", 4, "%specValue"),
    Case("OpUntypedVariableKHR.IdResultType.Type", "OpUntypedVariableKHR", 0, "%ptr"),
    Case("OpUntypedVariableKHR.StorageClass.Storage", "OpUntypedVariableKHR", 2, "Private"),
    Case("OpUntypedVariableKHR.StorageClass.Generic", "OpUntypedVariableKHR", Vector(0 -> "%ugptr", 2 -> "Generic")),
    Case("OpUntypedAccessChainKHR.IdResultType.Type", "OpUntypedAccessChainKHR", 0, "%ptr"),
    Case("OpUntypedAccessChainKHR.BaseType.Type", "OpUntypedAccessChainKHR", 2, "%sv"),
    Case("OpUntypedAccessChainKHR.Base.Type", "OpUntypedAccessChainKHR", 3, "%one"),
    Case("OpUntypedAccessChainKHR.IdResultType.Storage", "OpUntypedAccessChainKHR", 0, "%upriv"),
    Case("OpUntypedAccessChainKHR.Indexes.Walk", "OpUntypedAccessChainKHR", 4, "%zero %zero"),
    Case("OpUntypedAccessChainKHR.Indexes.Structure", "OpUntypedAccessChainKHR", 4, "%five"),
    Case("OpUntypedAccessChainKHR.Indexes.Structure", "OpUntypedAccessChainKHR", 4, "%specValue"),
    Case("OpUntypedInBoundsAccessChainKHR.IdResultType.Type", "OpUntypedInBoundsAccessChainKHR", 0, "%ptr"),
    Case("OpUntypedInBoundsAccessChainKHR.BaseType.Type", "OpUntypedInBoundsAccessChainKHR", 2, "%sv"),
    Case("OpUntypedInBoundsAccessChainKHR.Base.Type", "OpUntypedInBoundsAccessChainKHR", 3, "%one"),
    Case("OpUntypedInBoundsAccessChainKHR.IdResultType.Storage", "OpUntypedInBoundsAccessChainKHR", 0, "%upriv"),
    Case("OpUntypedInBoundsAccessChainKHR.Indexes.Walk", "OpUntypedInBoundsAccessChainKHR", 4, "%zero %zero"),
    Case("OpUntypedInBoundsAccessChainKHR.Indexes.Structure", "OpUntypedInBoundsAccessChainKHR", 4, "%five"),
    Case("OpUntypedInBoundsAccessChainKHR.Indexes.Structure", "OpUntypedInBoundsAccessChainKHR", 4, "%specValue"),
    Case("OpUntypedPtrAccessChainKHR.IdResultType.Type", "OpUntypedPtrAccessChainKHR", 0, "%ptr"),
    Case("OpUntypedPtrAccessChainKHR.BaseType.Type", "OpUntypedPtrAccessChainKHR", 2, "%sv"),
    Case("OpUntypedPtrAccessChainKHR.Base.Type", "OpUntypedPtrAccessChainKHR", 3, "%one"),
    Case("OpUntypedPtrAccessChainKHR.IdResultType.Storage", "OpUntypedPtrAccessChainKHR", 0, "%upriv"),
    Case("OpUntypedPtrAccessChainKHR.Indexes.Walk", "OpUntypedPtrAccessChainKHR", 5, "%zero %zero"),
    Case("OpUntypedPtrAccessChainKHR.Indexes.Structure", "OpUntypedPtrAccessChainKHR", 5, "%five"),
    Case("OpUntypedPtrAccessChainKHR.Indexes.Structure", "OpUntypedPtrAccessChainKHR", 5, "%specValue"),
    Case("OpUntypedInBoundsPtrAccessChainKHR.IdResultType.Type", "OpUntypedInBoundsPtrAccessChainKHR", 0, "%ptr"),
    Case("OpUntypedInBoundsPtrAccessChainKHR.BaseType.Type", "OpUntypedInBoundsPtrAccessChainKHR", 2, "%sv"),
    Case("OpUntypedInBoundsPtrAccessChainKHR.Base.Type", "OpUntypedInBoundsPtrAccessChainKHR", 3, "%one"),
    Case(
      "OpUntypedInBoundsPtrAccessChainKHR.IdResultType.Storage",
      "OpUntypedInBoundsPtrAccessChainKHR",
      0,
      "%upriv"
    ),
    Case("OpUntypedInBoundsPtrAccessChainKHR.Indexes.Walk", "OpUntypedInBoundsPtrAccessChainKHR", 5, "%zero %zero"),
    Case(
      "OpUntypedInBoundsPtrAccessChainKHR.Indexes.Structure",
      "OpUntypedInBoundsPtrAccessChainKHR",
      5,
      "%five"
    ),
    Case(
      "OpUntypedInBoundsPtrAccessChainKHR.Indexes.Structure",
      "OpUntypedInBoundsPtrAccessChainKHR",
      5,
      "%specValue"
    ),
    Case("OpUntypedPrefetchKHR.PointerType.Storage", "OpUntypedPrefetchKHR", 0, "%ptr"),
    Case("OpUntypedPrefetchKHR.NumBytes.Type", "OpUntypedPrefetchKHR", 1, "%fval"),
    Case(
      "OpUntypedArrayLengthKHR",
      Vector(0 -> "%fval"),
      Vector("IdResultType", "OpUntypedArrayLengthKHR.IdResultType.Type")
    ),
    Case("OpUntypedArrayLengthKHR.Pointer.Type", "OpUntypedArrayLengthKHR", 3, "%one"),
    Case("OpUntypedArrayLengthKHR.Arraymember.Bounds", "OpUntypedArrayLengthKHR", 4, "0"),
    Case("OpUntypedArrayLengthKHR.Arraymember.Bounds", "OpUntypedArrayLengthKHR", 4, "5"),
    Case("OpUntypedArrayLengthKHR.IdResultType.Type", "OpUntypedArrayLengthKHR", 0, "%long"),
    Case("OpUntypedArrayLengthKHR.IdResultType.Type", "OpUntypedArrayLengthKHR", 0, "%vsint"),
    Case("OpGroupAll.IdResultType", "OpGroupAll", 0, "%int"),
    Case("OpGroupBroadcast.IdResultType", "OpGroupBroadcast", 0, "%ptr", also = Vector(3 -> "%ptrVal")),
    Case("OpGroupIAdd.IdResultType", "OpGroupIAdd", 0, "%float", also = Vector(4 -> "%fval")),
    Case("OpGroupFMin.IdResultType", "OpGroupFMin", 0, "%int", also = Vector(4 -> "%one")),
    Case(
      "OpGroupNonUniformBroadcast.IdResultType",
      "OpGroupNonUniformBroadcast",
      0,
      "%ptr",
      also = Vector(3 -> "%ptrVal")
    ),
    Case("OpGroupNonUniformShuffle.IdResultType", "OpGroupNonUniformShuffle", 0, "%ptr", also = Vector(3 -> "%ptrVal")),
    Case(
      "OpGroupNonUniformQuadSwap.IdResultType",
      "OpGroupNonUniformQuadSwap",
      0,
      "%ptr",
      also = Vector(3 -> "%ptrVal")
    ),
    Case("OpGroupBroadcast.Value", "OpGroupBroadcast", 3, "%one"),
    Case("OpGroupBroadcast.LocalId", "OpGroupBroadcast", 4, "%fval"),
    Case("OpGroupIAdd.X", "OpGroupIAdd", 4, "%fval"),
    Case("OpGroupFMin.X", "OpGroupFMin", 4, "%one"),
    Case("OpGroupNonUniformBroadcast.Value", "OpGroupNonUniformBroadcast", 3, "%fval"),
    Case("OpGroupNonUniformBroadcast.InvocationId", "OpGroupNonUniformBroadcast", 4, "%fval"),
    Case("OpGroupNonUniformBallot.IdResultType", "OpGroupNonUniformBallot", 0, "%v4float"),
    Case("OpGroupNonUniformBallot.Predicate", "OpGroupNonUniformBallot", 3, "%one"),
    Case("OpGroupNonUniformShuffle.Value", "OpGroupNonUniformShuffle", 3, "%fval"),
    Case("OpGroupNonUniformShuffle.InvocationId", "OpGroupNonUniformShuffle", 4, "%fval"),
    Case("OpGroupNonUniformQuadSwap.Value", "OpGroupNonUniformQuadSwap", 3, "%fval"),
    Case(
      "OpGroupNonUniformQuadSwap",
      Vector(4 -> "%fval"),
      Vector("OpGroupNonUniformQuadSwap.Direction", "OpGroupNonUniformQuadSwap.Direction.Value")
    ),
    Case("OpTypeSampledImage.ImageType", "OpTypeSampledImage", 1, "%float"),
    Case("OpSampledImage.IdResultType", "OpSampledImage", 0, "%img"),
    Case("OpSampledImage.Image", "OpSampledImage", 2, "%sampVal"),
    Case(
      "OpSampledImage",
      Vector(2 -> "%imgBufferVal"),
      Vector("OpSampledImage.Image.NotBuffer", "OpSampledImage.ImageType.Vulkan")
    ),
    Case("OpSampledImage.Sampler", "OpSampledImage", 3, "%imgVal"),
    Case("OpSampledImage.ImageType.Vulkan", "OpSampledImage", 0, "%siMS"),
    Case(
      "OpSampledImage",
      Vector(0 -> "%siDepth"),
      Vector.empty[String],
      Validation.Environment.VulkanCompute
    ),
    Case(
      "OpSampledImage",
      Vector(0 -> "%siOCLDepth"),
      Vector("OpSampledImage.ImageType.OpenCL"),
      Validation.Environment.OpenCLCompute,
      "OpSampledImage.OpenCL"
    ),
    Case("OpImage.IdResultType", "OpImage", 0, "%si"),
    Case("OpImage.SampledImage.Class", "OpImage", 2, "%imgVal"),
    Case("OpImage.SampledImage.ImageType", "OpImage", 2, "%siBufferVal"),
    Case("OpImageTexelPointer.IdResultType", "OpImageTexelPointer", 0, "%ptr", also = Vector(2 -> "%imageIntPtrVal")),
    Case("OpImageTexelPointer.Image", "OpImageTexelPointer", 2, "%intPtrVal"),
    Case("OpImageTexelPointer.Image", "OpImageTexelPointer", 2, "%one"),
    Case("OpImageTexelPointer.Image", "OpImageTexelPointer", 2, "%imgVal"),
    Case("OpImageTexelPointer.Image.SampledType", "OpImageTexelPointer", 2, "%imageIntPtrVal"),
    Case("OpImageTexelPointer.Coordinate.Dimensions", "OpImageTexelPointer", 3, "%v3intVal"),
    Case("OpImageTexelPointer.Sample", "OpImageTexelPointer", 4, "%fval"),
    Case("OpImageFetch.IdResultType.Components", "OpImageFetch", 0, "%float"),
    Case("OpImageFetch.IdResultType.SampledType", "OpImageFetch", 0, "%v4int"),
    Case("OpImageFetch.Image", "OpImageFetch", 2, "%siVal"),
    Case("OpImageFetch.Coordinate", "OpImageFetch", 3, "%fval"),
    Case("OpImageSampleImplicitLod.IdResultType.Components", "OpImageSampleImplicitLod", 0, "%float"),
    Case("OpImageSampleImplicitLod.IdResultType.SampledType", "OpImageSampleImplicitLod", 0, "%v4int"),
    Case("OpImageSampleImplicitLod.SampledImage.Class", "OpImageSampleImplicitLod", 2, "%imgVal"),
    Case("OpImageSampleImplicitLod.SampledImage.Constraints", "OpImageSampleImplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleImplicitLod.Coordinate", "OpImageSampleImplicitLod", 3, "%v2intVal"),
    Case("OpImageSampleImplicitLod.Coordinate.Dimensions", "OpImageSampleImplicitLod", 3, "%fval"),
    Case(
      "OpImageSampleImplicitLod",
      Vector(3 -> "%v2intVal"),
      Vector("OpImageSampleImplicitLod.Coordinate"),
      Validation.Environment.VulkanCompute,
      "OpImageSampleImplicitLod.half"
    ),
    Case("OpImageSampleImplicitLod.Coordinate", "OpImageSampleImplicitLod", 3, "%v2halfVal"),
    Case("OpImageSampleExplicitLod.IdResultType.Components", "OpImageSampleExplicitLod", 0, "%float"),
    Case("OpImageSampleExplicitLod.IdResultType.SampledType", "OpImageSampleExplicitLod", 0, "%v4int"),
    Case("OpImageSampleExplicitLod.SampledImage.Class", "OpImageSampleExplicitLod", 2, "%imgVal"),
    Case("OpImageSampleExplicitLod.SampledImage.Constraints", "OpImageSampleExplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleExplicitLod.Coordinate.Type", "OpImageSampleExplicitLod", 3, "%v2doubleVal"),
    Case("OpImageSampleExplicitLod.Coordinate.Kernel", "OpImageSampleExplicitLod", 3, "%v2intVal"),
    Case("OpImageSampleExplicitLod.Coordinate.Dimensions", "OpImageSampleExplicitLod", 3, "%fval"),
    Case("OpImageSampleDrefImplicitLod.IdResultType.Class", "OpImageSampleDrefImplicitLod", 0, "%v4float"),
    Case("OpImageSampleDrefImplicitLod.IdResultType.SampledType", "OpImageSampleDrefImplicitLod", 0, "%int"),
    Case("OpImageSampleDrefImplicitLod.SampledImage.Class", "OpImageSampleDrefImplicitLod", 2, "%imgVal"),
    Case("OpImageSampleDrefImplicitLod.SampledImage.Constraints", "OpImageSampleDrefImplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleDrefImplicitLod.Coordinate.Type", "OpImageSampleDrefImplicitLod", 3, "%v2intVal"),
    Case("OpImageSampleDrefImplicitLod.Coordinate.Dimensions", "OpImageSampleDrefImplicitLod", 3, "%fval"),
    Case("OpImageSampleDrefImplicitLod.Dref.Value", "OpImageSampleDrefImplicitLod", 4, "%v2floatVal"),
    Case("OpImageSampleDrefExplicitLod.IdResultType.Class", "OpImageSampleDrefExplicitLod", 0, "%v4float"),
    Case("OpImageSampleDrefExplicitLod.IdResultType.SampledType", "OpImageSampleDrefExplicitLod", 0, "%int"),
    Case("OpImageSampleDrefExplicitLod.SampledImage.Class", "OpImageSampleDrefExplicitLod", 2, "%imgVal"),
    Case("OpImageSampleDrefExplicitLod.SampledImage.Constraints", "OpImageSampleDrefExplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleDrefExplicitLod.Coordinate.Type", "OpImageSampleDrefExplicitLod", 3, "%v2intVal"),
    Case("OpImageSampleDrefExplicitLod.Coordinate.Dimensions", "OpImageSampleDrefExplicitLod", 3, "%fval"),
    Case("OpImageSampleDrefExplicitLod.Dref.Value", "OpImageSampleDrefExplicitLod", 4, "%v2floatVal"),
    Case("OpImageSampleProjImplicitLod.IdResultType.Components", "OpImageSampleProjImplicitLod", 0, "%float"),
    Case("OpImageSampleProjImplicitLod.IdResultType.SampledType", "OpImageSampleProjImplicitLod", 0, "%v4int"),
    Case("OpImageSampleProjImplicitLod.SampledImage.Class", "OpImageSampleProjImplicitLod", 2, "%imgVal"),
    Case("OpImageSampleProjImplicitLod.SampledImage.Constraints", "OpImageSampleProjImplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleProjImplicitLod.Coordinate.Type", "OpImageSampleProjImplicitLod", 3, "%v3intVal"),
    Case("OpImageSampleProjImplicitLod.Coordinate.ProjDimensions", "OpImageSampleProjImplicitLod", 3, "%v2floatVal"),
    Case("OpImageSampleProjExplicitLod.IdResultType.Components", "OpImageSampleProjExplicitLod", 0, "%float"),
    Case("OpImageSampleProjExplicitLod.IdResultType.SampledType", "OpImageSampleProjExplicitLod", 0, "%v4int"),
    Case("OpImageSampleProjExplicitLod.SampledImage.Class", "OpImageSampleProjExplicitLod", 2, "%imgVal"),
    Case("OpImageSampleProjExplicitLod.SampledImage.Constraints", "OpImageSampleProjExplicitLod", 2, "%siBufferVal"),
    Case("OpImageSampleProjExplicitLod.Coordinate.Type", "OpImageSampleProjExplicitLod", 3, "%v3intVal"),
    Case("OpImageSampleProjExplicitLod.Coordinate.ProjDimensions", "OpImageSampleProjExplicitLod", 3, "%v2floatVal"),
    Case("OpImageSampleProjDrefImplicitLod.IdResultType.Class", "OpImageSampleProjDrefImplicitLod", 0, "%v4float"),
    Case("OpImageSampleProjDrefImplicitLod.IdResultType.SampledType", "OpImageSampleProjDrefImplicitLod", 0, "%int"),
    Case("OpImageSampleProjDrefImplicitLod.SampledImage.Class", "OpImageSampleProjDrefImplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSampleProjDrefImplicitLod.SampledImage.Constraints",
      "OpImageSampleProjDrefImplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSampleProjDrefImplicitLod.Coordinate.Type", "OpImageSampleProjDrefImplicitLod", 3, "%v3intVal"),
    Case(
      "OpImageSampleProjDrefImplicitLod.Coordinate.ProjDimensions",
      "OpImageSampleProjDrefImplicitLod",
      3,
      "%v2floatVal"
    ),
    Case("OpImageSampleProjDrefImplicitLod.Dref.Value", "OpImageSampleProjDrefImplicitLod", 4, "%v2floatVal"),
    Case("OpImageSampleProjDrefExplicitLod.IdResultType.Class", "OpImageSampleProjDrefExplicitLod", 0, "%v4float"),
    Case("OpImageSampleProjDrefExplicitLod.IdResultType.SampledType", "OpImageSampleProjDrefExplicitLod", 0, "%int"),
    Case("OpImageSampleProjDrefExplicitLod.SampledImage.Class", "OpImageSampleProjDrefExplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSampleProjDrefExplicitLod.SampledImage.Constraints",
      "OpImageSampleProjDrefExplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSampleProjDrefExplicitLod.Coordinate.Type", "OpImageSampleProjDrefExplicitLod", 3, "%v3intVal"),
    Case(
      "OpImageSampleProjDrefExplicitLod.Coordinate.ProjDimensions",
      "OpImageSampleProjDrefExplicitLod",
      3,
      "%v2floatVal"
    ),
    Case("OpImageSampleProjDrefExplicitLod.Dref.Value", "OpImageSampleProjDrefExplicitLod", 4, "%v2floatVal"),
    Case("OpImageRead.IdResultType.Shape", "OpImageRead", 0, "%texelPtr"),
    Case("OpImageRead.IdResultType.SampledType", "OpImageRead", 0, "%v4int"),
    Case("OpImageRead.Image", "OpImageRead", 2, "%siVal"),
    Case("OpImageRead.Coordinate", "OpImageRead", 3, "%yes"),
    Case("OpImageWrite.Image", "OpImageWrite", 0, "%siVal"),
    Case("OpImageWrite.Coordinate", "OpImageWrite", 1, "%yes"),
    Case("OpImageWrite.Texel.Shape", "OpImageWrite", 2, "%texelPtrVal"),
    Case("OpImageWrite.Texel.SampledType", "OpImageWrite", 2, "%v4int"),
    Case("OpImageFetch.Coordinate.Dimensions", "OpImageFetch", 3, "%one"),
    Case("OpImageGather.IdResultType.Components", "OpImageGather", 0, "%float"),
    Case("OpImageGather.IdResultType.SampledType", "OpImageGather", 0, "%v4int"),
    Case("OpImageGather.SampledImage.Class", "OpImageGather", 2, "%imgVal"),
    Case("OpImageGather.SampledImage.Constraints", "OpImageGather", 2, "%siBufferVal"),
    Case("OpImageGather.Coordinate", "OpImageGather", 3, "%v2intVal"),
    Case("OpImageGather.Coordinate.Dimensions", "OpImageGather", 3, "%fval"),
    Case("OpImageGather.Component", "OpImageGather", 4, "%v2intVal"),
    Case("OpImageDrefGather.IdResultType.Components", "OpImageDrefGather", 0, "%float"),
    Case("OpImageDrefGather.IdResultType.SampledType", "OpImageDrefGather", 0, "%v4int"),
    Case("OpImageDrefGather.SampledImage.Class", "OpImageDrefGather", 2, "%imgVal"),
    Case("OpImageDrefGather.SampledImage.Constraints", "OpImageDrefGather", 2, "%siBufferVal"),
    Case("OpImageDrefGather.Coordinate", "OpImageDrefGather", 3, "%v2intVal"),
    Case("OpImageDrefGather.Coordinate.Dimensions", "OpImageDrefGather", 3, "%fval"),
    Case("OpImageDrefGather.Dref", "OpImageDrefGather", 4, "%v2floatVal"),
    Case("OpImageRead.Coordinate.Dimensions", "OpImageRead", 3, "%one"),
    Case("OpImageWrite.Coordinate.Dimensions", "OpImageWrite", 1, "%one"),
    Case("ImageOperands.NonZero", "OpImageSampleImplicitLod", 4, "None", also = Vector(5 -> "")),
    Case("ImageOperands.Bias", "OpImageSampleImplicitLod", 5, "%v2floatVal"),
    Case("ImageOperands.MinLod", "OpImageSampleImplicitLod", 4, "MinLod", also = Vector(5 -> "%v2floatVal")),
    Case("ImageOperands.Lod", "OpImageSampleExplicitLod", 5, "%v2floatVal"),
    Case(
      "OpImageSampleExplicitLod",
      Vector(5 -> "%v2intVal"),
      Vector("ImageOperands.Grad.Dx"),
      Validation.Environment.VulkanCompute,
      "OpImageSampleExplicitLod.grad"
    ),
    Case(
      "OpImageSampleExplicitLod",
      Vector(6 -> "%v2intVal"),
      Vector("ImageOperands.Grad.Dy"),
      Validation.Environment.VulkanCompute,
      "OpImageSampleExplicitLod.grad"
    ),
    Case("ImageOperands.ConstOffset", "OpImageGather", 5, "ConstOffset", also = Vector(6 -> "%v2intVal")),
    Case("ImageOperands.ConstOffset", "OpImageGather", 5, "ConstOffset", also = Vector(6 -> "%v2floatConst")),
    Case("ImageOperands.Offset", "OpImageGather", 6, "%v2floatVal"),
    Case(
      "OpImageGather",
      Vector(6 -> "%v2intConst"),
      Vector("ImageOperands.ConstOffsets"),
      Validation.Environment.VulkanCompute,
      "OpImageGather.constoffsets"
    ),
    Case(
      "OpImageGather",
      Vector(6 -> "%v2floatConst"),
      Vector("ImageOperands.ConstOffset"),
      Validation.Environment.VulkanCompute,
      "OpImageGather.replicate"
    ),
    Case("ImageOperands.Sample", "OpImageFetch", 5, "%fval"),
    Case("ImageOperands.MakeTexelAvailable", "OpImageWrite", 4, "%notscope"),
    Case("ImageOperands.MakeTexelVisible", "OpImageRead", 5, "%notscope"),
    Case("OpImageSparseSampleImplicitLod.IdResultType.Struct", "OpImageSparseSampleImplicitLod", 0, "%v4float"),
    Case(
      "OpImageSparseSampleImplicitLod.IdResultType.ResidencyCode",
      "OpImageSparseSampleImplicitLod",
      0,
      "%sparseFloatStruct"
    ),
    Case("OpImageSparseSampleImplicitLod.IdResultType.Texel", "OpImageSparseSampleImplicitLod", 0, "%sparseIntStruct"),
    Case("OpImageSparseSampleImplicitLod.SampledImage.Class", "OpImageSparseSampleImplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSparseSampleImplicitLod.SampledImage.Constraints",
      "OpImageSparseSampleImplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSparseSampleImplicitLod.Coordinate.Type", "OpImageSparseSampleImplicitLod", 3, "%v2intVal"),
    Case("OpImageSparseSampleImplicitLod.Coordinate.Dimensions", "OpImageSparseSampleImplicitLod", 3, "%fval"),
    Case("OpImageSparseSampleExplicitLod.IdResultType.Struct", "OpImageSparseSampleExplicitLod", 0, "%v4float"),
    Case(
      "OpImageSparseSampleExplicitLod.IdResultType.ResidencyCode",
      "OpImageSparseSampleExplicitLod",
      0,
      "%sparseFloatStruct"
    ),
    Case("OpImageSparseSampleExplicitLod.IdResultType.Texel", "OpImageSparseSampleExplicitLod", 0, "%sparseIntStruct"),
    Case("OpImageSparseSampleExplicitLod.SampledImage.Class", "OpImageSparseSampleExplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSparseSampleExplicitLod.SampledImage.Constraints",
      "OpImageSparseSampleExplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSparseSampleExplicitLod.Coordinate.Type", "OpImageSparseSampleExplicitLod", 3, "%v2doubleVal"),
    Case("OpImageSparseSampleExplicitLod.Coordinate.Dimensions", "OpImageSparseSampleExplicitLod", 3, "%fval"),
    Case("OpImageSparseSampleDrefImplicitLod.IdResultType.Struct", "OpImageSparseSampleDrefImplicitLod", 0, "%v4float"),
    Case(
      "OpImageSparseSampleDrefImplicitLod.IdResultType.ResidencyCode",
      "OpImageSparseSampleDrefImplicitLod",
      0,
      "%sparseFloatScalarStruct"
    ),
    Case(
      "OpImageSparseSampleDrefImplicitLod.IdResultType.Texel",
      "OpImageSparseSampleDrefImplicitLod",
      0,
      "%sparseStruct"
    ),
    Case("OpImageSparseSampleDrefImplicitLod.SampledImage.Class", "OpImageSparseSampleDrefImplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSparseSampleDrefImplicitLod.SampledImage.Constraints",
      "OpImageSparseSampleDrefImplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSparseSampleDrefImplicitLod.Coordinate.Type", "OpImageSparseSampleDrefImplicitLod", 3, "%v2intVal"),
    Case("OpImageSparseSampleDrefImplicitLod.Coordinate.Dimensions", "OpImageSparseSampleDrefImplicitLod", 3, "%fval"),
    Case("OpImageSparseSampleDrefExplicitLod.IdResultType.Struct", "OpImageSparseSampleDrefExplicitLod", 0, "%v4float"),
    Case(
      "OpImageSparseSampleDrefExplicitLod.IdResultType.ResidencyCode",
      "OpImageSparseSampleDrefExplicitLod",
      0,
      "%sparseFloatScalarStruct"
    ),
    Case(
      "OpImageSparseSampleDrefExplicitLod.IdResultType.Texel",
      "OpImageSparseSampleDrefExplicitLod",
      0,
      "%sparseStruct"
    ),
    Case("OpImageSparseSampleDrefExplicitLod.SampledImage.Class", "OpImageSparseSampleDrefExplicitLod", 2, "%imgVal"),
    Case(
      "OpImageSparseSampleDrefExplicitLod.SampledImage.Constraints",
      "OpImageSparseSampleDrefExplicitLod",
      2,
      "%siBufferVal"
    ),
    Case("OpImageSparseSampleDrefExplicitLod.Coordinate.Type", "OpImageSparseSampleDrefExplicitLod", 3, "%v2intVal"),
    Case("OpImageSparseSampleDrefExplicitLod.Coordinate.Dimensions", "OpImageSparseSampleDrefExplicitLod", 3, "%fval"),
    Case("OpImageSparseSampleExplicitLod.Coordinate.Kernel", "OpImageSparseSampleExplicitLod", 3, "%v2intVal"),
    Case("OpImageSparseSampleDrefImplicitLod.Dref.Value", "OpImageSparseSampleDrefImplicitLod", 4, "%v2floatVal"),
    Case("OpImageSparseSampleDrefExplicitLod.Dref.Value", "OpImageSparseSampleDrefExplicitLod", 4, "%v2floatVal"),
    Case("OpImageSparseFetch.IdResultType.Struct", "OpImageSparseFetch", 0, "%v4float"),
    Case("OpImageSparseFetch.IdResultType.ResidencyCode", "OpImageSparseFetch", 0, "%sparseFloatStruct"),
    Case("OpImageSparseFetch.IdResultType.Texel", "OpImageSparseFetch", 0, "%sparseIntStruct"),
    Case("OpImageSparseFetch.Image.NotCube", "OpImageSparseFetch", 2, "%imgCubeVal", also = Vector(3 -> "%v3intVal")),
    Case("OpImageSparseFetch.Coordinate", "OpImageSparseFetch", 3, "%fval"),
    Case("OpImageSparseFetch.Coordinate.Dimensions", "OpImageSparseFetch", 3, "%one"),
    Case("OpImageSparseGather.IdResultType.Struct", "OpImageSparseGather", 0, "%v4float"),
    Case("OpImageSparseGather.IdResultType.ResidencyCode", "OpImageSparseGather", 0, "%sparseFloatStruct"),
    Case("OpImageSparseGather.IdResultType.Texel", "OpImageSparseGather", 0, "%sparseIntStruct"),
    Case("OpImageSparseGather.SampledImage.Class", "OpImageSparseGather", 2, "%imgVal"),
    Case("OpImageSparseGather.SampledImage.Constraints", "OpImageSparseGather", 2, "%siBufferVal"),
    Case("OpImageSparseGather.Coordinate", "OpImageSparseGather", 3, "%v2intVal"),
    Case("OpImageSparseGather.Coordinate.Dimensions", "OpImageSparseGather", 3, "%fval"),
    Case("OpImageSparseDrefGather.IdResultType.Struct", "OpImageSparseDrefGather", 0, "%v4float"),
    Case("OpImageSparseDrefGather.IdResultType.ResidencyCode", "OpImageSparseDrefGather", 0, "%sparseFloatStruct"),
    Case("OpImageSparseDrefGather.IdResultType.Texel", "OpImageSparseDrefGather", 0, "%sparseIntStruct"),
    Case("OpImageSparseDrefGather.SampledImage.Class", "OpImageSparseDrefGather", 2, "%imgVal"),
    Case("OpImageSparseDrefGather.SampledImage.Constraints", "OpImageSparseDrefGather", 2, "%siBufferVal"),
    Case("OpImageSparseDrefGather.Coordinate", "OpImageSparseDrefGather", 3, "%v2intVal"),
    Case("OpImageSparseDrefGather.Coordinate.Dimensions", "OpImageSparseDrefGather", 3, "%fval"),
    Case("OpImageSparseGather.Component", "OpImageSparseGather", 4, "%v2intVal"),
    Case("OpImageSparseDrefGather.Dref", "OpImageSparseDrefGather", 4, "%v2floatVal"),
    Case("OpImageSparseTexelsResident.IdResultType", "OpImageSparseTexelsResident", 0, "%int"),
    Case("OpImageSparseRead.IdResultType.Struct", "OpImageSparseRead", 0, "%v4float"),
    Case("OpImageSparseRead.IdResultType.ResidencyCode", "OpImageSparseRead", 0, "%sparseFloatStruct"),
    Case("OpImageSparseRead.IdResultType.Texel", "OpImageSparseRead", 0, "%sparseBoolStruct"),
    Case("OpImageSparseRead.Image", "OpImageSparseRead", 2, "%imgVal"),
    Case("OpImageSparseRead.Image.NotSubpass", "OpImageSparseRead", 2, "%imgSubpassVal"),
    Case("OpImageSparseRead.Coordinate", "OpImageSparseRead", 3, "%doubleVal"),
    Case("OpImageSparseRead.Coordinate.Dimensions", "OpImageSparseRead", 3, "%one"),
    Case("OpImageQuerySizeLod.IdResultType", "OpImageQuerySizeLod", 0, "%float"),
    Case("OpImageQuerySizeLod.Image", "OpImageQuerySizeLod", 2, "%siVal"),
    Case("OpImageQuerySizeLod.LevelofDetail", "OpImageQuerySizeLod", 3, "%fval"),
    Case("OpImageQuerySizeLod.IdResultType.Components", "OpImageQuerySizeLod", 0, "%v3int"),
    Case("OpImageQueryFormat.IdResultType", "OpImageQueryFormat", 0, "%float"),
    Case("OpImageQueryFormat.Image", "OpImageQueryFormat", 2, "%one"),
    Case("OpImageQueryOrder.IdResultType", "OpImageQueryOrder", 0, "%float"),
    Case("OpImageQueryOrder.Image", "OpImageQueryOrder", 2, "%one"),
    Case("OpImageQuerySize.IdResultType", "OpImageQuerySize", 0, "%float"),
    Case("OpImageQuerySize.Image", "OpImageQuerySize", 2, "%siVal"),
    Case("OpImageQuerySize.Image.MSOrSampled", "OpImageQuerySize", 2, "%imgVal"),
    Case("OpImageQuerySize.IdResultType.Components", "OpImageQuerySize", 0, "%v3int"),
    Case("OpImageQueryLod.IdResultType", "OpImageQueryLod", 0, "%v4float"),
    Case("OpImageQueryLod.SampledImage", "OpImageQueryLod", 2, "%siBufferVal"),
    Case("OpImageQueryLod.Coordinate", "OpImageQueryLod", 3, "%v2intVal"),
    Case("OpImageQueryLevels.IdResultType", "OpImageQueryLevels", 0, "%float"),
    Case("OpImageQueryLevels.Image", "OpImageQueryLevels", 2, "%imgBufferVal"),
    Case("OpImageQuerySamples.IdResultType", "OpImageQuerySamples", 0, "%float"),
    Case("OpImageQuerySamples.Image", "OpImageQuerySamples", 2, "%imgVal"),
    Case("GLSL.std.450.Sqrt.x.Component", "OpExtInst.Sqrt", 4, "%one", also = Vector(0 -> "%int")),
    Case("GLSL.std.450.Sqrt.x.SameType", "OpExtInst.Sqrt", 4, "%v2floatVal"),
    Case("GLSL.std.450.FAbs.x.Component", "OpExtInst.FAbs", 4, "%one", also = Vector(0 -> "%int")),
    Case("GLSL.std.450.FAbs.x.SameType", "OpExtInst.FAbs", 4, "%v2floatVal"),
    Case("GLSL.std.450.SAbs.ResultType.Integer", "OpExtInst.SAbs", 0, "%float"),
    Case("GLSL.std.450.SAbs.x.Integer", "OpExtInst.SAbs", 4, "%fval"),
    Case("GLSL.std.450.SAbs.x.SameShape", "OpExtInst.SAbs", 4, "%longVal"),
    Case("GLSL.std.450.FClamp.x.Type", "OpExtInst.FClamp", 4, "%one"),
    Case("GLSL.std.450.FClamp.minVal.Type", "OpExtInst.FClamp", 5, "%one"),
    Case("GLSL.std.450.FClamp.maxVal.Type", "OpExtInst.FClamp", 6, "%one"),
    Case("GLSL.std.450.Step.edge.Type", "OpExtInst.Step", 4, "%one"),
    Case("GLSL.std.450.Step.x.Type", "OpExtInst.Step", 5, "%one"),
    Case("GLSL.std.450.PackSnorm4x8.v.Components", "OpExtInst.PackSnorm4x8", 4, "%v2floatVal"),
    Case("GLSL.std.450.PackSnorm4x8.ResultType.ResultType", "OpExtInst.PackSnorm4x8", 0, "%v2int"),
    Case("GLSL.std.450.UnpackDouble2x32.ResultType.ResultType", "OpExtInst.UnpackDouble2x32", 0, "%int"),
    Case(
      "OpMemoryModel",
      Vector(1 -> "Vulkan"),
      Vector("OpMemoryModel.MemoryModel", "OpMemoryModel.MemoryModel.version")
    ),
    Case("OpDecorate", Vector(1 -> "Coherent"), Vector("OpDecorate.Decoration")),
    Case("OpDecorate", Vector(1 -> "Volatile"), Vector("OpDecorate.Decoration")),
    Case("OpMemberDecorate", Vector(2 -> "Volatile"), Vector("OpMemberDecorate.Decoration")),
    Case("OpMemberDecorate", Vector(2 -> "Coherent"), Vector("OpMemberDecorate.Decoration")),
    Case("OpMemoryBarrier", Vector(0 -> "%device"), Vector("IdScope")),
    Case("OpLoad", Vector(3 -> "NonPrivatePointer"), Vector("OpLoad.MemoryAccess")),
    Case(
      "OpLoad",
      Vector(3 -> "MakePointerAvailable %scope"),
      Vector("MemoryAccess", "OpLoad.MemoryAccess")
    ),
    Case("OpStore", Vector(2 -> "NonPrivatePointer"), Vector("OpStore.MemoryAccess")),
    Case(
      "OpStore",
      Vector(2 -> "MakePointerVisible %scope"),
      Vector("MemoryAccess", "OpStore.MemoryAccess")
    ),
    Case("OpAtomicLoad", Vector(2 -> "%privvar"), Vector("OpAtomicLoad.Pointer.storage")),
    Case("OpAtomicStore", Vector(0 -> "%privvar"), Vector("OpAtomicStore.Pointer.storage")),
    Case("OpAtomicExchange", Vector(2 -> "%privvar"), Vector("OpAtomicExchange.Pointer.storage")),
    Case("OpAtomicCompareExchange", Vector(2 -> "%privvar"), Vector("OpAtomicCompareExchange.Pointer.storage")),
    Case("OpAtomicCompareExchangeWeak", Vector(2 -> "%privvar"), Vector("OpAtomicCompareExchangeWeak.Pointer.storage")),
    Case("OpAtomicIIncrement", Vector(2 -> "%privvar"), Vector("OpAtomicIIncrement.Pointer.storage")),
    Case("OpAtomicIDecrement", Vector(2 -> "%privvar"), Vector("OpAtomicIDecrement.Pointer.storage")),
    Case("OpAtomicIAdd", Vector(2 -> "%privvar"), Vector("OpAtomicIAdd.Pointer.storage")),
    Case("OpAtomicISub", Vector(2 -> "%privvar"), Vector("OpAtomicISub.Pointer.storage")),
    Case("OpAtomicSMin", Vector(2 -> "%privvar"), Vector("OpAtomicSMin.Pointer.storage")),
    Case("OpAtomicUMin", Vector(2 -> "%privvar"), Vector("OpAtomicUMin.Pointer.storage")),
    Case("OpAtomicSMax", Vector(2 -> "%privvar"), Vector("OpAtomicSMax.Pointer.storage")),
    Case("OpAtomicUMax", Vector(2 -> "%privvar"), Vector("OpAtomicUMax.Pointer.storage")),
    Case("OpAtomicAnd", Vector(2 -> "%privvar"), Vector("OpAtomicAnd.Pointer.storage")),
    Case("OpAtomicOr", Vector(2 -> "%privvar"), Vector("OpAtomicOr.Pointer.storage")),
    Case("OpAtomicXor", Vector(2 -> "%privvar"), Vector("OpAtomicXor.Pointer.storage")),
    Case("OpAtomicFlagTestAndSet", Vector(2 -> "%privvar"), Vector("OpAtomicFlagTestAndSet.Pointer.storage")),
    Case("OpAtomicFlagClear", Vector(0 -> "%privvar"), Vector("OpAtomicFlagClear.Pointer.storage")),
    Case(
      "OpAtomicFMinEXT",
      Vector(2 -> "%privvar"),
      Vector("OpAtomicFMinEXT.Pointer", "OpAtomicFMinEXT.Pointer.storage")
    ),
    Case(
      "OpAtomicFMaxEXT",
      Vector(2 -> "%privvar"),
      Vector("OpAtomicFMaxEXT.Pointer", "OpAtomicFMaxEXT.Pointer.storage")
    ),
    Case(
      "OpAtomicFAddEXT",
      Vector(2 -> "%privvar"),
      Vector("OpAtomicFAddEXT.Pointer", "OpAtomicFAddEXT.Pointer.storage")
    ),
    Case(
      "OpAtomicISub",
      Vector(2 -> "%var"),
      Vector("OpAtomicISub.Pointer.storage"),
      Validation.Environment.VulkanCompute
    ),
    Case("OpGroupNonUniformElect", Vector(2 -> "%scope"), Vector("OpGroupNonUniformElect.Execution")),
    Case("OpGroupNonUniformAll", Vector(2 -> "%scope"), Vector("OpGroupNonUniformAll.Execution")),
    Case("OpGroupNonUniformAny", Vector(2 -> "%scope"), Vector("OpGroupNonUniformAny.Execution")),
    Case("OpGroupNonUniformAllEqual", Vector(2 -> "%scope"), Vector("OpGroupNonUniformAllEqual.Execution")),
    Case("OpGroupNonUniformBroadcast", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBroadcast.Execution")),
    Case("OpGroupNonUniformBroadcastFirst", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBroadcastFirst.Execution")),
    Case("OpGroupNonUniformBallot", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBallot.Execution")),
    Case("OpGroupNonUniformInverseBallot", Vector(2 -> "%scope"), Vector("OpGroupNonUniformInverseBallot.Execution")),
    Case(
      "OpGroupNonUniformBallotBitExtract",
      Vector(2 -> "%scope"),
      Vector("OpGroupNonUniformBallotBitExtract.Execution")
    ),
    Case("OpGroupNonUniformBallotBitCount", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBallotBitCount.Execution")),
    Case("OpGroupNonUniformBallotFindLSB", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBallotFindLSB.Execution")),
    Case("OpGroupNonUniformBallotFindMSB", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBallotFindMSB.Execution")),
    Case("OpGroupNonUniformShuffle", Vector(2 -> "%scope"), Vector("OpGroupNonUniformShuffle.Execution")),
    Case("OpGroupNonUniformShuffleXor", Vector(2 -> "%scope"), Vector("OpGroupNonUniformShuffleXor.Execution")),
    Case("OpGroupNonUniformShuffleUp", Vector(2 -> "%scope"), Vector("OpGroupNonUniformShuffleUp.Execution")),
    Case("OpGroupNonUniformShuffleDown", Vector(2 -> "%scope"), Vector("OpGroupNonUniformShuffleDown.Execution")),
    Case("OpGroupNonUniformIAdd", Vector(2 -> "%scope"), Vector("OpGroupNonUniformIAdd.Execution")),
    Case("OpGroupNonUniformFAdd", Vector(2 -> "%scope"), Vector("OpGroupNonUniformFAdd.Execution")),
    Case("OpGroupNonUniformIMul", Vector(2 -> "%scope"), Vector("OpGroupNonUniformIMul.Execution")),
    Case("OpGroupNonUniformFMul", Vector(2 -> "%scope"), Vector("OpGroupNonUniformFMul.Execution")),
    Case("OpGroupNonUniformSMin", Vector(2 -> "%scope"), Vector("OpGroupNonUniformSMin.Execution")),
    Case("OpGroupNonUniformUMin", Vector(2 -> "%scope"), Vector("OpGroupNonUniformUMin.Execution")),
    Case("OpGroupNonUniformFMin", Vector(2 -> "%scope"), Vector("OpGroupNonUniformFMin.Execution")),
    Case("OpGroupNonUniformSMax", Vector(2 -> "%scope"), Vector("OpGroupNonUniformSMax.Execution")),
    Case("OpGroupNonUniformUMax", Vector(2 -> "%scope"), Vector("OpGroupNonUniformUMax.Execution")),
    Case("OpGroupNonUniformFMax", Vector(2 -> "%scope"), Vector("OpGroupNonUniformFMax.Execution")),
    Case("OpGroupNonUniformBitwiseAnd", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBitwiseAnd.Execution")),
    Case("OpGroupNonUniformBitwiseOr", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBitwiseOr.Execution")),
    Case("OpGroupNonUniformBitwiseXor", Vector(2 -> "%scope"), Vector("OpGroupNonUniformBitwiseXor.Execution")),
    Case("OpGroupNonUniformLogicalAnd", Vector(2 -> "%scope"), Vector("OpGroupNonUniformLogicalAnd.Execution")),
    Case("OpGroupNonUniformLogicalOr", Vector(2 -> "%scope"), Vector("OpGroupNonUniformLogicalOr.Execution")),
    Case("OpGroupNonUniformLogicalXor", Vector(2 -> "%scope"), Vector("OpGroupNonUniformLogicalXor.Execution")),
    Case("OpGroupNonUniformQuadBroadcast", Vector(2 -> "%scope"), Vector("OpGroupNonUniformQuadBroadcast.Execution")),
    Case("OpGroupNonUniformQuadSwap", Vector(2 -> "%scope"), Vector("OpGroupNonUniformQuadSwap.Execution")),
    Case("OpGroupNonUniformRotateKHR", Vector(2 -> "%device"), Vector("OpGroupNonUniformRotateKHR.Execution"))
  ) ++ openCLCases ++ atomicCases ++ atomicExtraCases ++ atomicComparatorCases ++ relationalCases ++ bitCases ++ bitExtraCases ++ compositeCases ++ memoryCases ++ constantCases ++ constantExtraCases ++ unknownCases ++ controlFlowCases ++ functionCases ++ nonUniformGroupCases ++ extensionCases ++ t546Cases

  private val nonUniformGroupCases: Vector[Case] = {
    val arithmetic = Vector(
      ("OpGroupNonUniformIAdd", "%float", "%fval"),
      ("OpGroupNonUniformIMul", "%float", "%fval"),
      ("OpGroupNonUniformSMin", "%float", "%fval"),
      ("OpGroupNonUniformSMax", "%float", "%fval"),
      ("OpGroupNonUniformBitwiseAnd", "%float", "%fval"),
      ("OpGroupNonUniformBitwiseOr", "%float", "%fval"),
      ("OpGroupNonUniformBitwiseXor", "%float", "%fval"),
      ("OpGroupNonUniformUMin", "%float", "%fval"),
      ("OpGroupNonUniformUMax", "%float", "%fval"),
      ("OpGroupNonUniformFAdd", "%int", "%one"),
      ("OpGroupNonUniformFMul", "%int", "%one"),
      ("OpGroupNonUniformFMin", "%int", "%one"),
      ("OpGroupNonUniformFMax", "%int", "%one"),
      ("OpGroupNonUniformLogicalAnd", "%int", "%one"),
      ("OpGroupNonUniformLogicalOr", "%int", "%one"),
      ("OpGroupNonUniformLogicalXor", "%int", "%one")
    )
    val arithmeticCases = arithmetic.flatMap { (opcode, wrongType, wrongValue) =>
      val witness = s"$opcode.cluster"
      Vector(
        Case(opcode, Vector(0 -> wrongType, 4 -> wrongValue), Vector(s"$opcode.IdResultType"), witness = witness),
        Case(opcode, Vector(4 -> wrongValue), Vector(s"$opcode.Value"), witness = witness),
        Case(opcode, Vector(5 -> "%fval"), Vector(s"$opcode.ClusterSize.Type"), witness = witness),
        Case(opcode, Vector(5 -> "%undefInt"), Vector(s"$opcode.ClusterSize.Constant"), witness = witness),
        Case(
          opcode,
          Vector(3 -> "ClusteredReduce", 5 -> ""),
          Vector(s"$opcode.Operation.ClusterSize"),
          witness = witness
        )
      )
    }
    arithmeticCases ++ Vector(
      Case("OpGroupNonUniformIAdd", Vector.empty, Vector.empty, "OpGroupNonUniformIAdd.partitioned"),
      Case("OpGroupNonUniformElect.IdResultType", "OpGroupNonUniformElect", 0, "%int"),
      Case("OpGroupNonUniformAll.IdResultType", "OpGroupNonUniformAll", 0, "%int"),
      Case("OpGroupNonUniformAll.Predicate", "OpGroupNonUniformAll", 3, "%one"),
      Case("OpGroupNonUniformAny.IdResultType", "OpGroupNonUniformAny", 0, "%int"),
      Case("OpGroupNonUniformAny.Predicate", "OpGroupNonUniformAny", 3, "%one"),
      Case("OpGroupNonUniformAllEqual.IdResultType", "OpGroupNonUniformAllEqual", 0, "%int"),
      Case("OpGroupNonUniformAllEqual.Value", "OpGroupNonUniformAllEqual", 3, "%main"),
      Case("OpGroupNonUniformBroadcastFirst.Value", "OpGroupNonUniformBroadcastFirst", 3, "%fval"),
      Case(
        "OpGroupNonUniformBroadcastFirst.IdResultType",
        "OpGroupNonUniformBroadcastFirst",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformInverseBallot.IdResultType", "OpGroupNonUniformInverseBallot", 0, "%int"),
      Case("OpGroupNonUniformInverseBallot.Value", "OpGroupNonUniformInverseBallot", 3, "%one"),
      Case("OpGroupNonUniformBallotBitExtract.IdResultType", "OpGroupNonUniformBallotBitExtract", 0, "%int"),
      Case("OpGroupNonUniformBallotBitExtract.Value", "OpGroupNonUniformBallotBitExtract", 3, "%one"),
      Case("OpGroupNonUniformBallotBitExtract.Index", "OpGroupNonUniformBallotBitExtract", 4, "%fval"),
      Case("OpGroupNonUniformBallotBitCount.IdResultType", "OpGroupNonUniformBallotBitCount", 0, "%float"),
      Case("OpGroupNonUniformBallotBitCount.Value", "OpGroupNonUniformBallotBitCount", 4, "%one"),
      Case("OpGroupNonUniformBallotFindLSB.IdResultType", "OpGroupNonUniformBallotFindLSB", 0, "%float"),
      Case("OpGroupNonUniformBallotFindLSB.Value", "OpGroupNonUniformBallotFindLSB", 3, "%one"),
      Case("OpGroupNonUniformBallotFindMSB.IdResultType", "OpGroupNonUniformBallotFindMSB", 0, "%float"),
      Case("OpGroupNonUniformBallotFindMSB.Value", "OpGroupNonUniformBallotFindMSB", 3, "%one"),
      Case(
        "OpGroupNonUniformShuffleXor.IdResultType",
        "OpGroupNonUniformShuffleXor",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformShuffleXor.Value", "OpGroupNonUniformShuffleXor", 3, "%fval"),
      Case("OpGroupNonUniformShuffleXor.Mask", "OpGroupNonUniformShuffleXor", 4, "%fval"),
      Case(
        "OpGroupNonUniformShuffleUp.IdResultType",
        "OpGroupNonUniformShuffleUp",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformShuffleUp.Value", "OpGroupNonUniformShuffleUp", 3, "%fval"),
      Case("OpGroupNonUniformShuffleUp.Delta", "OpGroupNonUniformShuffleUp", 4, "%fval"),
      Case(
        "OpGroupNonUniformShuffleDown.IdResultType",
        "OpGroupNonUniformShuffleDown",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformShuffleDown.Value", "OpGroupNonUniformShuffleDown", 3, "%fval"),
      Case("OpGroupNonUniformShuffleDown.Delta", "OpGroupNonUniformShuffleDown", 4, "%fval"),
      Case(
        "OpGroupNonUniformQuadBroadcast.IdResultType",
        "OpGroupNonUniformQuadBroadcast",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformQuadBroadcast.Value", "OpGroupNonUniformQuadBroadcast", 3, "%fval"),
      Case("OpGroupNonUniformQuadBroadcast.Index", "OpGroupNonUniformQuadBroadcast", 4, "%fval"),
      Case("OpGroupNonUniformQuadBroadcast.Index.Version", "OpGroupNonUniformQuadBroadcast", 4, "%undefInt"),
      Case("OpGroupNonUniformBroadcast.InvocationId.Version", "OpGroupNonUniformBroadcast", 4, "%undefInt"),
      Case("OpGroupNonUniformBroadcast", Vector(4 -> "%nullInt"), Vector.empty, "OpGroupNonUniformBroadcast"),
      Case("OpGroupNonUniformQuadSwap.Direction.Constant", "OpGroupNonUniformQuadSwap", 4, "%undefInt"),
      Case("OpGroupNonUniformQuadSwap.Direction.Value", "OpGroupNonUniformQuadSwap", 4, "%five"),
      Case(
        "OpGroupNonUniformRotateKHR.IdResultType",
        "OpGroupNonUniformRotateKHR",
        0,
        "%void",
        also = Vector(3 -> "%main")
      ),
      Case("OpGroupNonUniformRotateKHR.Value", "OpGroupNonUniformRotateKHR", 3, "%fval"),
      Case("OpGroupNonUniformRotateKHR.Delta", "OpGroupNonUniformRotateKHR", 4, "%fval"),
      Case("OpGroupNonUniformRotateKHR.ClusterSize.Type", "OpGroupNonUniformRotateKHR", 5, "%fval"),
      Case("OpGroupNonUniformRotateKHR.ClusterSize.Constant", "OpGroupNonUniformRotateKHR", 5, "%undefInt"),
      Case("OpSubgroupBallotKHR", Vector(0 -> "%int"), Vector("OpSubgroupBallotKHR.IdResultType")),
      Case("OpSubgroupBallotKHR", Vector(2 -> "%one"), Vector("OpSubgroupBallotKHR.Predicate")),
      Case(
        "OpSubgroupFirstInvocationKHR",
        Vector(0 -> "%long"),
        Vector("OpSubgroupFirstInvocationKHR.IdResultType", "OpSubgroupFirstInvocationKHR.Value")
      ),
      Case("OpSubgroupFirstInvocationKHR", Vector(2 -> "%fval"), Vector("OpSubgroupFirstInvocationKHR.Value")),
      Case(
        "OpSubgroupReadInvocationKHR",
        Vector(0 -> "%long"),
        Vector("OpSubgroupReadInvocationKHR.IdResultType", "OpSubgroupReadInvocationKHR.Value")
      ),
      Case("OpSubgroupReadInvocationKHR", Vector(2 -> "%fval"), Vector("OpSubgroupReadInvocationKHR.Value")),
      Case("OpSubgroupAllKHR", Vector(0 -> "%int"), Vector("OpSubgroupAllKHR.IdResultType")),
      Case("OpSubgroupAllKHR", Vector(2 -> "%one"), Vector("OpSubgroupAllKHR.Predicate")),
      Case("OpSubgroupAnyKHR", Vector(0 -> "%int"), Vector("OpSubgroupAnyKHR.IdResultType")),
      Case("OpSubgroupAnyKHR", Vector(2 -> "%one"), Vector("OpSubgroupAnyKHR.Predicate")),
      Case("OpSubgroupAllEqualKHR", Vector(0 -> "%int"), Vector("OpSubgroupAllEqualKHR.IdResultType")),
      Case("OpSubgroupAllEqualKHR", Vector(2 -> "%one"), Vector("OpSubgroupAllEqualKHR.Predicate")),
      Case("OpAssumeTrueKHR", Vector(0 -> "%int"), Vector("OpAssumeTrueKHR.Condition")),
      Case(
        "OpExpectKHR",
        Vector(0 -> "%float"),
        Vector("OpExpectKHR.IdResultType", "OpExpectKHR.Value", "OpExpectKHR.ExpectedValue")
      ),
      Case("OpExpectKHR", Vector(2 -> "%fval"), Vector("OpExpectKHR.Value")),
      Case("OpExpectKHR", Vector(3 -> "%fval"), Vector("OpExpectKHR.ExpectedValue")),
      Case("OpConvertFToBF16INTEL", Vector(0 -> "%int"), Vector("OpConvertFToBF16INTEL.IdResultType")),
      Case("OpConvertFToBF16INTEL", Vector(2 -> "%one"), Vector("OpConvertFToBF16INTEL.FloatValue")),
      Case("OpConvertFToBF16INTEL", Vector(2 -> "%vec2fVal"), Vector("OpConvertFToBF16INTEL.FloatValue")),
      Case("OpConvertBF16ToFINTEL", Vector(0 -> "%short"), Vector("OpConvertBF16ToFINTEL.IdResultType")),
      Case("OpConvertBF16ToFINTEL", Vector(2 -> "%fval"), Vector("OpConvertBF16ToFINTEL.BFloat16Value")),
      Case("OpConvertBF16ToFINTEL", Vector(2 -> "%vivec2Val"), Vector("OpConvertBF16ToFINTEL.BFloat16Value")),
      Case(
        "OpAtomicFAddEXT",
        Vector(0 -> "%int"),
        Vector("OpAtomicFAddEXT.IdResultType", "OpAtomicFAddEXT.Value", "OpAtomicFAddEXT.Pointer")
      ),
      Case("OpAtomicFAddEXT", Vector(2 -> "%wgvar"), Vector("OpAtomicFAddEXT.Pointer")),
      Case("OpAtomicFAddEXT", Vector(5 -> "%one"), Vector("OpAtomicFAddEXT.Value")),
      Case(
        "OpAtomicFMinEXT",
        Vector(0 -> "%int"),
        Vector("OpAtomicFMinEXT.IdResultType", "OpAtomicFMinEXT.Value", "OpAtomicFMinEXT.Pointer")
      ),
      Case("OpAtomicFMinEXT", Vector(2 -> "%wgvar"), Vector("OpAtomicFMinEXT.Pointer")),
      Case("OpAtomicFMinEXT", Vector(5 -> "%one"), Vector("OpAtomicFMinEXT.Value")),
      Case(
        "OpAtomicFMaxEXT",
        Vector(0 -> "%int"),
        Vector("OpAtomicFMaxEXT.IdResultType", "OpAtomicFMaxEXT.Value", "OpAtomicFMaxEXT.Pointer")
      ),
      Case("OpAtomicFMaxEXT", Vector(2 -> "%wgvar"), Vector("OpAtomicFMaxEXT.Pointer")),
      Case("OpAtomicFMaxEXT", Vector(5 -> "%one"), Vector("OpAtomicFMaxEXT.Value"))
    )
  }

  private val t546Cases: Vector[Case] = {
    val intelBinary = Vector(
      ("OpAbsISubINTEL", "%vsint", "%minus"),
      ("OpAbsUSubINTEL", "%vsint", "%minus"),
      ("OpIAddSatINTEL", "%float", "%fval"),
      ("OpUAddSatINTEL", "%vsint", "%minus"),
      ("OpIAverageINTEL", "%float", "%fval"),
      ("OpUAverageINTEL", "%vsint", "%minus"),
      ("OpIAverageRoundedINTEL", "%float", "%fval"),
      ("OpUAverageRoundedINTEL", "%vsint", "%minus"),
      ("OpISubSatINTEL", "%float", "%fval"),
      ("OpUSubSatINTEL", "%vsint", "%minus"),
      ("OpIMul32x16INTEL", "%long", "%lone"),
      ("OpUMul32x16INTEL", "%long", "%lone")
    )
    val intelBinaryCases = intelBinary.flatMap { (opcode, wrongResult, matchingValue) =>
      Vector(
        Case(
          opcode,
          Vector(0 -> wrongResult, 2 -> matchingValue, 3 -> matchingValue),
          Vector(s"$opcode.IdResultType")
        ),
        Case(s"$opcode.Operand1", opcode, 2, "%fval"),
        Case(s"$opcode.Operand2", opcode, 3, "%fval")
      )
    }
    val intelUnaryCases = Vector("OpUCountLeadingZerosINTEL", "OpUCountTrailingZerosINTEL").flatMap { opcode =>
      Vector(
        Case(opcode, Vector(0 -> "%long", 2 -> "%lone"), Vector(s"$opcode.IdResultType")),
        Case(s"$opcode.Operand", opcode, 2, "%fval")
      )
    }
    intelBinaryCases ++ intelUnaryCases ++ Vector(
      Case("OpGroupNonUniformPartitionEXT.IdResultType", "OpGroupNonUniformPartitionEXT", 0, "%int"),
      Case("OpGroupNonUniformPartitionEXT.Value", "OpGroupNonUniformPartitionEXT", 2, "%main"),
      Case("OpConstantCompositeReplicateEXT.IdResultType", "OpConstantCompositeReplicateEXT", 0, "%int"),
      Case("OpConstantCompositeReplicateEXT.Value", "OpConstantCompositeReplicateEXT", 2, "%fval"),
      Case("OpConstantCompositeReplicateEXT.Value.IdClass", "OpConstantCompositeReplicateEXT", 2, "%spec"),
      Case("OpSpecConstantCompositeReplicateEXT.IdResultType", "OpSpecConstantCompositeReplicateEXT", 0, "%int"),
      Case("OpSpecConstantCompositeReplicateEXT.Value", "OpSpecConstantCompositeReplicateEXT", 2, "%fval"),
      Case(
        "OpSpecConstantCompositeReplicateEXT",
        Vector(2 -> "%privvar"),
        Vector("OpSpecConstantCompositeReplicateEXT.Value", "OpSpecConstantCompositeReplicateEXT.Value.IdClass"),
        Validation.Environment.VulkanCompute
      ),
      Case("OpCompositeConstructReplicateEXT.IdResultType", "OpCompositeConstructReplicateEXT", 0, "%int"),
      Case("OpCompositeConstructReplicateEXT.Value", "OpCompositeConstructReplicateEXT", 2, "%fval"),
      Case("OpBitcastExtractEXT.IdResultType", "OpBitcastExtractEXT", 0, "%struct"),
      Case("OpBitcastExtractEXT.Base", "OpBitcastExtractEXT", 2, "%struct"),
      Case("OpBitcastExtractEXT.Base.Width", "OpBitcastExtractEXT", Vector(0 -> "%long", 2 -> "%fval")),
      Case("OpBitcastExtractEXT.Offset", "OpBitcastExtractEXT", 3, "%fval"),
      Case(
        "OpCooperativeMatrixLoadKHR",
        Vector(0 -> "%float"),
        Vector("OpCooperativeMatrixLoadKHR.IdResultType")
      ),
      Case(
        "OpBitwiseFunctionINTEL",
        Vector(0 -> "%float", 2 -> "%fval", 3 -> "%fval", 4 -> "%fval"),
        Vector("OpBitwiseFunctionINTEL.IdResultType")
      ),
      Case("OpBitwiseFunctionINTEL", Vector(2 -> "%fval"), Vector("OpBitwiseFunctionINTEL.A")),
      Case("OpBitwiseFunctionINTEL", Vector(3 -> "%fval"), Vector("OpBitwiseFunctionINTEL.B")),
      Case("OpBitwiseFunctionINTEL", Vector(4 -> "%fval"), Vector("OpBitwiseFunctionINTEL.C")),
      Case("OpBitwiseFunctionINTEL", Vector(5 -> "%undefInt"), Vector("OpBitwiseFunctionINTEL.LUTIndex"))
    )
  }

  private case class ModuleCase(
      rule: String,
      valid: String,
      broken: String,
      environment: Validation.Environment = Validation.Environment.OpenCLLibrary
  )

  private val cooperativeVectorCases: Vector[Case] = Vector(
    Case("OpTypeVectorIdEXT", Vector(1 -> "%struct"), Vector("OpTypeVectorIdEXT.ComponentType")),
    Case("OpTypeVectorIdEXT", Vector(2 -> "%nonconst"), Vector("OpTypeVectorIdEXT.ComponentCount")),
    Case("OpCooperativeVectorLoadNV", Vector(0 -> "%float"), Vector("OpCooperativeVectorLoadNV.IdResultType")),
    Case("OpCooperativeVectorLoadNV", Vector(2 -> "%one"), Vector("OpCooperativeVectorLoadNV.Pointer")),
    Case("OpCooperativeVectorStoreNV", Vector(0 -> "%one"), Vector("OpCooperativeVectorStoreNV.Pointer")),
    Case("OpCooperativeVectorStoreNV", Vector(2 -> "%one"), Vector("OpCooperativeVectorStoreNV.Object")),
    Case(
      "OpCooperativeVectorMatrixMulAddNV",
      Vector(0 -> "%float"),
      Vector("OpCooperativeVectorMatrixMulAddNV.IdResultType")
    ),
    Case("OpCooperativeVectorMatrixMulAddNV", Vector(2 -> "%one"), Vector("OpCooperativeVectorMatrixMulAddNV.Input")),
    Case("OpCooperativeVectorMatrixMulAddNV", Vector(4 -> "%one"), Vector("OpCooperativeVectorMatrixMulAddNV.Matrix")),
    Case(
      "OpCooperativeVectorMatrixMulNV",
      Vector(0 -> "%float"),
      Vector("OpCooperativeVectorMatrixMulNV.IdResultType")
    ),
    Case("OpCooperativeVectorMatrixMulNV", Vector(2 -> "%one"), Vector("OpCooperativeVectorMatrixMulNV.Input")),
    Case(
      "OpCooperativeVectorOuterProductAccumulateNV",
      Vector(2 -> "%one"),
      Vector("OpCooperativeVectorOuterProductAccumulateNV.A")
    ),
    Case(
      "OpCooperativeVectorOuterProductAccumulateNV",
      Vector(3 -> "%one"),
      Vector("OpCooperativeVectorOuterProductAccumulateNV.B")
    ),
    Case(
      "OpCooperativeVectorReduceSumAccumulateNV",
      Vector(2 -> "%one"),
      Vector("OpCooperativeVectorReduceSumAccumulateNV.V")
    ),
    Case("OpCooperativeVectorLoadNV", Vector(3 -> "%fval"), Vector("OpCooperativeVectorLoadNV.Offset")),
    Case(
      "OpCooperativeVectorLoadNV",
      Vector(4 -> "MakePointerAvailable|NonPrivatePointer %scope"),
      Vector("OpCooperativeVectorLoadNV.MemoryAccess")
    ),
    Case("OpCooperativeVectorStoreNV", Vector(1 -> "%fval"), Vector("OpCooperativeVectorStoreNV.Offset")),
    Case(
      "OpCooperativeVectorStoreNV",
      Vector(3 -> "MakePointerVisible|NonPrivatePointer %scope"),
      Vector("OpCooperativeVectorStoreNV.MemoryAccess")
    )
  ) ++ operandCases(
    "OpCooperativeVectorMatrixMulAddNV",
    Vector(
      (3, "%fval", "InputInterpretation"),
      (5, "%fval", "MatrixOffset"),
      (6, "%fval", "MatrixInterpretation"),
      (7, "%one", "Bias"),
      (8, "%fval", "BiasOffset"),
      (9, "%fval", "BiasInterpretation"),
      (10, "%fval", "M"),
      (11, "%fval", "K"),
      (12, "%fval", "MemoryLayout"),
      (13, "%one", "Transpose")
    )
  ) ++ operandCases(
    "OpCooperativeVectorMatrixMulNV",
    Vector(
      (3, "%fval", "InputInterpretation"),
      (4, "%one", "Matrix"),
      (5, "%fval", "MatrixOffset"),
      (6, "%fval", "MatrixInterpretation"),
      (7, "%fval", "M"),
      (8, "%fval", "K"),
      (9, "%fval", "MemoryLayout"),
      (10, "%one", "Transpose")
    )
  ) ++ operandCases(
    "OpCooperativeVectorOuterProductAccumulateNV",
    Vector(
      (0, "%one", "Pointer"),
      (1, "%fval", "Offset"),
      (4, "%fval", "MemoryLayout"),
      (5, "%fval", "MatrixInterpretation"),
      (6, "%fval", "MatrixStride")
    )
  ) ++ operandCases(
    "OpCooperativeVectorReduceSumAccumulateNV",
    Vector(
      (0, "%one", "Pointer"),
      (1, "%fval", "Offset")
    )
  )

  private val tensorARMCases: Vector[Case] = Vector(
    Case("OpTypeTensorARM", Vector(1 -> "%struct"), Vector("OpTypeTensorARM.ElementType")),
    Case("OpTypeTensorARM", Vector(2 -> "%nonconst"), Vector("OpTypeTensorARM.Rank")),
    Case("OpTypeTensorARM", Vector(3 -> "%one"), Vector("OpTypeTensorARM.Shape")),
    Case("OpTensorReadARM", Vector(0 -> "%ptr"), Vector("OpTensorReadARM.IdResultType")),
    Case("OpTensorReadARM", Vector(2 -> "%one"), Vector("OpTensorReadARM.Tensor")),
    Case("OpTensorReadARM", Vector(3 -> "%one"), Vector("OpTensorReadARM.Coordinates")),
    Case("OpTensorWriteARM", Vector(0 -> "%one"), Vector("OpTensorWriteARM.Tensor")),
    Case("OpTensorWriteARM", Vector(1 -> "%one"), Vector("OpTensorWriteARM.Coordinates")),
    Case("OpTensorWriteARM", Vector(2 -> "%ptr"), Vector("OpTensorWriteARM.Object")),
    Case("OpTensorQuerySizeARM", Vector(0 -> "%float"), Vector("OpTensorQuerySizeARM.IdResultType")),
    Case("OpTensorQuerySizeARM", Vector(3 -> "%nonconst"), Vector("OpTensorQuerySizeARM.Dimension")),
    Case("OpTensorQuerySizeARM", Vector(2 -> "%one"), Vector("OpTensorQuerySizeARM.Tensor")),
    Case(
      "OpTensorReadARM",
      Vector(4 -> "MakeElementAvailableARM|NonPrivateElementARM %scope"),
      Vector("OpTensorReadARM.TensorOperands")
    ),
    Case(
      "OpTensorWriteARM",
      Vector(3 -> "OutOfBoundsValueARM %one"),
      Vector("OpTensorWriteARM.TensorOperands.OutOfBoundsValueARM")
    ),
    Case(
      "OpTensorWriteARM",
      Vector(3 -> "MakeElementVisibleARM|NonPrivateElementARM %scope"),
      Vector("OpTensorWriteARM.TensorOperands.MakeElementVisibleARM")
    ),
    Case("OpTensorWriteARM", Vector(3 -> "MakeElementAvailableARM %scope"), Vector("TensorOperands.NonPrivateElement"))
  )

  private val intelOperandCases: Vector[Case] = Vector(
    Case(
      "OpSubgroupMatrixMultiplyAccumulateINTEL",
      Vector(2 -> "%fval"),
      Vector("OpSubgroupMatrixMultiplyAccumulateINTEL.KDim")
    ),
    Case(
      "OpSubgroupMatrixMultiplyAccumulateINTEL",
      Vector(3 -> "%wgvar"),
      Vector("OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixA")
    ),
    Case(
      "OpSubgroupMatrixMultiplyAccumulateINTEL",
      Vector(4 -> "%wgvar"),
      Vector("OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixB")
    ),
    Case(
      "OpSubgroupMatrixMultiplyAccumulateINTEL",
      Vector(5 -> "%wgvar"),
      Vector("OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixC")
    ),
    Case("OpAliasScopeDeclINTEL", Vector(1 -> "%one"), Vector("OpAliasScopeDeclINTEL.AliasDomain")),
    Case("OpAliasScopeListDeclINTEL", Vector(1 -> "%one"), Vector("OpAliasScopeListDeclINTEL.AliasScope")),
    Case("OpTypeStructContinuedINTEL", Vector(0 -> "%one"), Vector("OpTypeStructContinuedINTEL.MemberTypes")),
    Case(
      "OpConstantCompositeContinuedINTEL",
      Vector(0 -> "%wgvar"),
      Vector("OpConstantCompositeContinuedINTEL.Constituents")
    ),
    Case(
      "OpSpecConstantCompositeContinuedINTEL",
      Vector(0 -> "%wgvar"),
      Vector("OpSpecConstantCompositeContinuedINTEL.Constituents")
    ),
    Case("OpVariableLengthArrayINTEL", Vector(2 -> "%fval"), Vector("OpVariableLengthArrayINTEL.Length")),
    Case("OpUntypedVariableLengthArrayINTEL", Vector(3 -> "%fval"), Vector("OpUntypedVariableLengthArrayINTEL.Length")),
    Case(
      "OpUntypedVariableLengthArrayINTEL",
      Vector(2 -> "%rt"),
      Vector("OpUntypedVariableLengthArrayINTEL.ElementType")
    ),
    Case(
      "OpUntypedVariableLengthArrayINTEL",
      Vector(2 -> "%rtstruct"),
      Vector("OpUntypedVariableLengthArrayINTEL.ElementType")
    ),
    Case("OpRestoreMemoryINTEL", Vector(0 -> "%one"), Vector("OpRestoreMemoryINTEL.Ptr"))
  )

  private def operandCases(opcode: String, entries: Vector[(Int, String, String)]): Vector[Case] =
    entries.map((index, breaking, rule) => Case(opcode, Vector(index -> breaking), Vector(s"$opcode.$rule")))

  private val blockIOCases: Vector[Case] =
    operandCases(
      "OpSubgroup2DBlockLoadINTEL",
      Vector(
        (0, "%zero", "ElementSize"),
        (1, "%fval", "BlockWidth"),
        (2, "%fval", "BlockHeight"),
        (3, "%fval", "BlockCount"),
        (4, "%ptrVal", "SrcBasePointer"),
        (5, "%fval", "MemoryWidth"),
        (6, "%fval", "MemoryHeight"),
        (7, "%fval", "MemoryPitch"),
        (8, "%one", "Coordinate"),
        (9, "%cptrVal", "DstPointer")
      )
    ) ++ operandCases(
      "OpSubgroup2DBlockLoadTransposeINTEL",
      Vector(
        (0, "%zero", "ElementSize"),
        (1, "%fval", "BlockWidth"),
        (2, "%fval", "BlockHeight"),
        (3, "%fval", "BlockCount"),
        (4, "%ptrVal", "SrcBasePointer"),
        (5, "%fval", "MemoryWidth"),
        (6, "%fval", "MemoryHeight"),
        (7, "%fval", "MemoryPitch"),
        (8, "%one", "Coordinate"),
        (9, "%cptrVal", "DstPointer")
      )
    ) ++ operandCases(
      "OpSubgroup2DBlockLoadTransformINTEL",
      Vector(
        (0, "%zero", "ElementSize"),
        (1, "%fval", "BlockWidth"),
        (2, "%fval", "BlockHeight"),
        (3, "%fval", "BlockCount"),
        (4, "%ptrVal", "SrcBasePointer"),
        (5, "%fval", "MemoryWidth"),
        (6, "%fval", "MemoryHeight"),
        (7, "%fval", "MemoryPitch"),
        (8, "%one", "Coordinate"),
        (9, "%cptrVal", "DstPointer")
      )
    ) ++ Vector(
      Case(
        "OpSubgroup2DBlockLoadTransformINTEL",
        Vector(9 -> "%fptrVal"),
        Vector("OpSubgroup2DBlockLoadTransformINTEL.DstPointer.Pointee")
      )
    ) ++ operandCases(
      "OpSubgroup2DBlockPrefetchINTEL",
      Vector(
        (0, "%zero", "ElementSize"),
        (1, "%fval", "BlockWidth"),
        (2, "%fval", "BlockHeight"),
        (3, "%fval", "BlockCount"),
        (4, "%elemVal", "SrcBasePointer"),
        (5, "%fval", "MemoryWidth"),
        (6, "%fval", "MemoryHeight"),
        (7, "%fval", "MemoryPitch"),
        (8, "%one", "Coordinate")
      )
    ) ++ operandCases(
      "OpSubgroup2DBlockStoreINTEL",
      Vector(
        (0, "%zero", "ElementSize"),
        (1, "%fval", "BlockWidth"),
        (2, "%fval", "BlockHeight"),
        (3, "%fval", "BlockCount"),
        (4, "%cptrVal", "SrcPointer"),
        (5, "%elemVal", "DstBasePointer"),
        (6, "%fval", "MemoryWidth"),
        (7, "%fval", "MemoryHeight"),
        (8, "%fval", "MemoryPitch"),
        (9, "%one", "Coordinate")
      )
    ) ++ operandCases(
      "OpPredicatedLoadINTEL",
      Vector(
        (2, "%one", "Pointer"),
        (3, "%one", "Predicate"),
        (4, "%fval", "DefaultValue"),
        (5, "Volatile", "MemoryAccess")
      )
    ) ++ operandCases(
      "OpPredicatedStoreINTEL",
      Vector(
        (0, "%one", "Pointer"),
        (1, "%ptrVal", "Object"),
        (2, "%one", "Predicate"),
        (3, "Volatile", "MemoryAccess")
      )
    ) ++ operandCases(
      "OpSubgroupBlockPrefetchINTEL",
      Vector(
        (0, "%elemVal", "Ptr"),
        (1, "%fval", "NumBytes")
      )
    ) ++ operandCases(
      "OpConvertHandleToImageINTEL",
      Vector(
        (2, "%one", "Operand.Pointer"),
        (2, "%floatPtrVal", "Operand.Pointee")
      )
    ) ++ operandCases(
      "OpConvertHandleToSamplerINTEL",
      Vector(
        (2, "%one", "Operand.Pointer"),
        (2, "%floatPtrVal", "Operand.Pointee")
      )
    ) ++ operandCases(
      "OpConvertHandleToSampledImageINTEL",
      Vector(
        (2, "%one", "Operand.Pointer"),
        (2, "%floatPtrVal", "Operand.Pointee")
      )
    ) ++ operandCases(
      "OpConstantFunctionPointerINTEL",
      Vector(
        (2, "%one", "Function")
      )
    ) ++ operandCases(
      "OpConditionalExtensionINTEL",
      Vector(
        (0, "%one", "Condition")
      )
    ) ++ operandCases(
      "OpConditionalEntryPointINTEL",
      Vector(
        (0, "%one", "Condition"),
        (2, "%one", "EntryPoint"),
        (4, "%one", "Interface")
      )
    ) ++ operandCases(
      "OpConditionalCapabilityINTEL",
      Vector(
        (0, "%one", "Condition")
      )
    )

  private val mediaBlockIOCases: Vector[Case] = Vector(
    Case(
      "OpSubgroupImageMediaBlockReadINTEL",
      Vector(0 -> "%struct"),
      Vector("OpSubgroupImageMediaBlockReadINTEL.IdResultType")
    ),
    Case(
      "OpSubgroupImageMediaBlockReadINTEL",
      Vector(2 -> "%imgVal"),
      Vector("OpSubgroupImageMediaBlockReadINTEL.Image")
    ),
    Case(
      "OpSubgroupImageMediaBlockReadINTEL",
      Vector(3 -> "%one"),
      Vector("OpSubgroupImageMediaBlockReadINTEL.Coordinate")
    ),
    Case(
      "OpSubgroupImageMediaBlockWriteINTEL",
      Vector(0 -> "%imgVal"),
      Vector("OpSubgroupImageMediaBlockWriteINTEL.Image")
    ),
    Case(
      "OpSubgroupImageMediaBlockWriteINTEL",
      Vector(1 -> "%one"),
      Vector("OpSubgroupImageMediaBlockWriteINTEL.Coordinate")
    ),
    Case(
      "OpSubgroupImageMediaBlockWriteINTEL",
      Vector(4 -> "%struct"),
      Vector("OpSubgroupImageMediaBlockWriteINTEL.Data")
    )
  )

  private val smallExtensionCases: Vector[Case] = Vector(
    Case(
      "OpFmaKHR",
      Vector(0 -> "%int"),
      Vector("OpFmaKHR.IdResultType", "OpFmaKHR.Operand1", "OpFmaKHR.Operand2", "OpFmaKHR.Operand3")
    ),
    Case("OpFmaKHR", Vector(2 -> "%one"), Vector("OpFmaKHR.Operand1")),
    Case("OpFmaKHR", Vector(3 -> "%one"), Vector("OpFmaKHR.Operand2")),
    Case("OpFmaKHR", Vector(4 -> "%one"), Vector("OpFmaKHR.Operand3")),
    Case("OpFreezeKHR", Vector(2 -> "%fval"), Vector("OpFreezeKHR.Value")),
    Case("OpRoundFToTF32INTEL", Vector(2 -> "%one"), Vector("OpRoundFToTF32INTEL.FloatValue")),
    Case(
      "OpRoundFToTF32INTEL",
      Vector(0 -> "%int"),
      Vector("OpRoundFToTF32INTEL.IdResultType", "OpRoundFToTF32INTEL.FloatValue")
    ),
    Case(
      "OpArithmeticFenceEXT",
      Vector(2 -> "%one"),
      Vector("OpArithmeticFenceEXT.Target", "OpArithmeticFenceEXT.IdResultType")
    ),
    Case("OpArithmeticFenceEXT", Vector(0 -> "%int"), Vector("OpArithmeticFenceEXT.IdResultType"))
  )

  private lazy val extensionCases: Vector[Case] =
    uniformGroupCases ++ maskedGatherScatterCases ++ subgroupCases ++ capabilityCases ++ cooperativeMatrixCases ++
      cooperativeMatrixNVCases ++ cooperativeMatrix2Cases ++ cooperativeVectorCases ++ tensorARMCases ++ mediaBlockIOCases ++ smallExtensionCases ++ intelOperandCases ++ blockIOCases ++ vendorCases ++ tensorAddressingCases

  private val cooperativeMatrix2Cases: Vector[Case] = Vector(
    Case("OpCooperativeMatrixConvertNV", Vector(0 -> "%float"), Vector("OpCooperativeMatrixConvertNV.IdResultType")),
    Case("OpCooperativeMatrixConvertNV", Vector(2 -> "%one"), Vector("OpCooperativeMatrixConvertNV.Matrix")),
    Case("OpCooperativeMatrixReduceNV", Vector(0 -> "%float"), Vector("OpCooperativeMatrixReduceNV.IdResultType")),
    Case("OpCooperativeMatrixReduceNV", Vector(2 -> "%one"), Vector("OpCooperativeMatrixReduceNV.Matrix")),
    Case("OpCooperativeMatrixReduceNV", Vector(4 -> "%one"), Vector("OpCooperativeMatrixReduceNV.CombineFunc")),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(0 -> "%float"),
      Vector("OpCooperativeMatrixLoadTensorNV.IdResultType", "OpCooperativeMatrixLoadTensorNV.Object")
    ),
    Case("OpCooperativeMatrixLoadTensorNV", Vector(2 -> "%one"), Vector("OpCooperativeMatrixLoadTensorNV.Pointer")),
    Case("OpCooperativeMatrixLoadTensorNV", Vector(3 -> "%one"), Vector("OpCooperativeMatrixLoadTensorNV.Object")),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(4 -> "%one"),
      Vector("OpCooperativeMatrixLoadTensorNV.TensorLayout")
    ),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(5 -> "MakePointerAvailable|NonPrivatePointer %scope"),
      Vector("OpCooperativeMatrixLoadTensorNV.MemoryOperand")
    ),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(6 -> "DecodeFunc %one"),
      Vector(
        "OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands",
        "OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands.DecodeFunc"
      )
    ),
    Case("OpCooperativeMatrixStoreTensorNV", Vector(0 -> "%one"), Vector("OpCooperativeMatrixStoreTensorNV.Pointer")),
    Case("OpCooperativeMatrixStoreTensorNV", Vector(1 -> "%one"), Vector("OpCooperativeMatrixStoreTensorNV.Object")),
    Case(
      "OpCooperativeMatrixStoreTensorNV",
      Vector(2 -> "%one"),
      Vector("OpCooperativeMatrixStoreTensorNV.TensorLayout")
    ),
    Case(
      "OpCooperativeMatrixStoreTensorNV",
      Vector(3 -> "MakePointerVisible|NonPrivatePointer %scope"),
      Vector("OpCooperativeMatrixStoreTensorNV.MemoryOperand")
    ),
    Case(
      "OpCooperativeMatrixStoreTensorNV",
      Vector(4 -> "DecodeFunc %one"),
      Vector("OpCooperativeMatrixStoreTensorNV.TensorAddressingOperands")
    ),
    Case(
      "OpCooperativeMatrixPerElementOpNV",
      Vector(0 -> "%float"),
      Vector("OpCooperativeMatrixPerElementOpNV.IdResultType")
    ),
    Case(
      "OpCooperativeMatrixPerElementOpNV",
      Vector(2 -> "%one"),
      Vector("OpCooperativeMatrixPerElementOpNV.IdResultType", "OpCooperativeMatrixPerElementOpNV.Matrix")
    ),
    Case("OpCooperativeMatrixPerElementOpNV", Vector(3 -> "%one"), Vector("OpCooperativeMatrixPerElementOpNV.Func")),
    Case(
      "OpCooperativeMatrixTransposeNV",
      Vector(0 -> "%float"),
      Vector("OpCooperativeMatrixTransposeNV.IdResultType")
    ),
    Case("OpCooperativeMatrixTransposeNV", Vector(2 -> "%one"), Vector("OpCooperativeMatrixTransposeNV.Matrix"))
  )

  private val cooperativeMatrixNVCases: Vector[Case] = Vector(
    Case("OpTypeCooperativeMatrixNV", Vector(1 -> "%struct"), Vector("OpTypeCooperativeMatrixNV.ComponentType")),
    Case("OpTypeCooperativeMatrixNV", Vector(3 -> "%nonconst"), Vector("OpTypeCooperativeMatrixNV.Rows")),
    Case("OpTypeCooperativeMatrixNV", Vector(4 -> "%nonconst"), Vector("OpTypeCooperativeMatrixNV.Columns")),
    Case("OpCooperativeMatrixLoadNV", Vector(0 -> "%float"), Vector("OpCooperativeMatrixLoadNV.IdResultType")),
    Case("OpCooperativeMatrixLoadNV", Vector(2 -> "%matCVal"), Vector("OpCooperativeMatrixLoadNV.Pointer")),
    Case("OpCooperativeMatrixLoadNV", Vector(3 -> "%fval"), Vector("OpCooperativeMatrixLoadNV.Stride")),
    Case("OpCooperativeMatrixLoadNV", Vector(4 -> "%one"), Vector("OpCooperativeMatrixLoadNV.ColumnMajor")),
    Case("OpCooperativeMatrixStoreNV", Vector(0 -> "%matCVal"), Vector("OpCooperativeMatrixStoreNV.Pointer")),
    Case("OpCooperativeMatrixStoreNV", Vector(1 -> "%one"), Vector("OpCooperativeMatrixStoreNV.Object")),
    Case("OpCooperativeMatrixStoreNV", Vector(2 -> "%fval"), Vector("OpCooperativeMatrixStoreNV.Stride")),
    Case("OpCooperativeMatrixStoreNV", Vector(3 -> "%one"), Vector("OpCooperativeMatrixStoreNV.ColumnMajor")),
    Case("OpCooperativeMatrixLengthNV", Vector(0 -> "%long"), Vector("OpCooperativeMatrixLengthNV.IdResultType")),
    Case("OpCooperativeMatrixLengthNV", Vector(2 -> "%int"), Vector("OpCooperativeMatrixLengthNV.Type")),
    Case("OpCooperativeMatrixMulAddNV", Vector(0 -> "%float"), Vector("OpCooperativeMatrixMulAddNV.IdResultType")),
    Case("OpCooperativeMatrixMulAddNV", Vector(2 -> "%one"), Vector("OpCooperativeMatrixMulAddNV.A")),
    Case("OpCooperativeMatrixMulAddNV", Vector(3 -> "%one"), Vector("OpCooperativeMatrixMulAddNV.B")),
    Case("OpCooperativeMatrixMulAddNV", Vector(4 -> "%one"), Vector("OpCooperativeMatrixMulAddNV.C")),
    Case(
      "OpCooperativeMatrixLoadNV",
      Vector(5 -> "MakePointerAvailable|NonPrivatePointer %scope"),
      Vector("OpCooperativeMatrixLoadNV.MemoryAccess")
    ),
    Case(
      "OpCooperativeMatrixStoreNV",
      Vector(4 -> "MakePointerVisible|NonPrivatePointer %scope"),
      Vector("OpCooperativeMatrixStoreNV.MemoryAccess")
    )
  )

  private val vendorCases: Vector[Case] = Vector(
    Case("OpRawAccessChainNV", Vector(2 -> "%wgvar"), Vector("OpRawAccessChainNV.Base")),
    Case("OpRawAccessChainNV", Vector(3 -> "%fval"), Vector("OpRawAccessChainNV.Bytestride")),
    Case("OpRawAccessChainNV", Vector(4 -> "%fval"), Vector("OpRawAccessChainNV.Elementindex")),
    Case("OpRawAccessChainNV", Vector(5 -> "%fval"), Vector("OpRawAccessChainNV.Byteoffset")),
    Case("OpExtractSubArrayQCOM", Vector(3 -> "%fval"), Vector("OpExtractSubArrayQCOM.index")),
    Case("OpExtractSubArrayQCOM", Vector(2 -> "%one"), Vector("OpExtractSubArrayQCOM.SourceArray")),
    Case("OpBitCastArrayQCOM", Vector(2 -> "%one"), Vector("OpBitCastArrayQCOM.SourceArray")),
    Case(
      "OpCooperativeMatrixReduceNV",
      Vector(3 -> "Row|2x2"),
      Vector("OpCooperativeMatrixReduceNV.Reduce")
    ),
    Case(
      "OpRawAccessChainNV",
      Vector(6 -> "RobustnessPerComponentNV|RobustnessPerElementNV"),
      Vector("OpRawAccessChainNV.RawAccessChainOperands")
    )
  )

  private val tensorAddressingCases: Vector[Case] =
    operandCases(
      "OpTypeTensorLayoutNV",
      Vector(
        (1, "%fval", "Dim"),
        (2, "%fval", "ClampMode")
      )
    ) ++ operandCases(
      "OpTypeTensorViewNV",
      Vector(
        (1, "%fval", "Dim"),
        (2, "%one", "HasDimensions"),
        (3, "%fval", "p")
      )
    ) ++ operandCases(
      "OpTensorLayoutSetBlockSizeNV",
      Vector(
        (2, "%tviewVal", "TensorLayout"),
        (3, "%fval", "BlockSize")
      )
    ) ++ operandCases(
      "OpTensorLayoutSetDimensionNV",
      Vector(
        (2, "%tviewVal", "TensorLayout"),
        (3, "%fval", "Dim")
      )
    ) ++ operandCases(
      "OpTensorLayoutSetStrideNV",
      Vector(
        (2, "%tviewVal", "TensorLayout"),
        (3, "%fval", "Stride")
      )
    ) ++ operandCases(
      "OpTensorLayoutSliceNV",
      Vector(
        (2, "%tviewVal", "TensorLayout"),
        (3, "%fval", "Operands")
      )
    ) ++ operandCases(
      "OpTensorLayoutSetClampValueNV",
      Vector(
        (2, "%tviewVal", "TensorLayout"),
        (3, "%fval", "Value")
      )
    ) ++ operandCases(
      "OpTensorViewSetDimensionNV",
      Vector(
        (2, "%tlayoutVal", "TensorView"),
        (3, "%fval", "Dim")
      )
    ) ++ operandCases(
      "OpTensorViewSetStrideNV",
      Vector(
        (2, "%tlayoutVal", "TensorView"),
        (3, "%fval", "Stride")
      )
    ) ++ operandCases(
      "OpTensorViewSetClipNV",
      Vector(
        (2, "%tlayoutVal", "TensorView"),
        (3, "%fval", "ClipRowOffset"),
        (4, "%fval", "ClipRowSpan"),
        (5, "%fval", "ClipColOffset"),
        (6, "%fval", "ClipColSpan")
      )
    )

  private val cooperativeMatrixCases: Vector[Case] = Vector(
    Case("OpTypeCooperativeMatrixKHR", Vector(1 -> "%struct"), Vector("OpTypeCooperativeMatrixKHR.ComponentType")),
    Case("OpTypeCooperativeMatrixKHR", Vector(2 -> "%nonconst"), Vector("OpTypeCooperativeMatrixKHR.Scope")),
    Case("OpTypeCooperativeMatrixKHR", Vector(3 -> "%nonconst"), Vector("OpTypeCooperativeMatrixKHR.Rows")),
    Case("OpTypeCooperativeMatrixKHR", Vector(4 -> "%nonconst"), Vector("OpTypeCooperativeMatrixKHR.Columns")),
    Case("OpTypeCooperativeMatrixKHR", Vector(5 -> "%five"), Vector("OpTypeCooperativeMatrixKHR.Use")),
    Case("OpCooperativeMatrixLengthKHR", Vector(0 -> "%long"), Vector("OpCooperativeMatrixLengthKHR.IdResultType")),
    Case("OpCooperativeMatrixLengthKHR", Vector(2 -> "%int"), Vector("OpCooperativeMatrixLengthKHR.Type")),
    Case("OpCooperativeMatrixLoadKHR", Vector(2 -> "%matCVal"), Vector("OpCooperativeMatrixLoadKHR.Pointer")),
    Case("OpCooperativeMatrixLoadKHR", Vector(3 -> "%nonconst"), Vector("OpCooperativeMatrixLoadKHR.MemoryLayout")),
    Case("OpCooperativeMatrixLoadKHR", Vector(4 -> "%fval"), Vector("OpCooperativeMatrixLoadKHR.Stride")),
    Case("OpCooperativeMatrixStoreKHR", Vector(0 -> "%matCVal"), Vector("OpCooperativeMatrixStoreKHR.Pointer")),
    Case("OpCooperativeMatrixStoreKHR", Vector(1 -> "%one"), Vector("OpCooperativeMatrixStoreKHR.Object")),
    Case("OpCooperativeMatrixStoreKHR", Vector(2 -> "%nonconst"), Vector("OpCooperativeMatrixStoreKHR.MemoryLayout")),
    Case("OpCooperativeMatrixStoreKHR", Vector(3 -> "%fval"), Vector("OpCooperativeMatrixStoreKHR.Stride")),
    Case("OpCooperativeMatrixMulAddKHR", Vector(0 -> "%float"), Vector("OpCooperativeMatrixMulAddKHR.IdResultType")),
    Case("OpCooperativeMatrixMulAddKHR", Vector(2 -> "%one"), Vector("OpCooperativeMatrixMulAddKHR.A")),
    Case("OpCooperativeMatrixMulAddKHR", Vector(3 -> "%one"), Vector("OpCooperativeMatrixMulAddKHR.B")),
    Case("OpCooperativeMatrixMulAddKHR", Vector(4 -> "%one"), Vector("OpCooperativeMatrixMulAddKHR.C"))
  )

  private val capabilityCases: Vector[Case] = Vector(
    Case("OpPtrDiff", Vector(0 -> "%float"), Vector("OpPtrDiff.IdResultType")),
    Case("OpInBoundsPtrAccessChain", Vector(2 -> "%one"), Vector("OpInBoundsPtrAccessChain.Base")),
    Case("OpInBoundsPtrAccessChain", Vector.empty, Vector.empty, "OpInBoundsPtrAccessChain.masked"),
    Case("OpInBoundsPtrAccessChain", Vector(4 -> "%fval"), Vector("OpInBoundsPtrAccessChain.Indexes")),
    Case("OpNamedBarrierInitialize", Vector(0 -> "%int"), Vector("OpNamedBarrierInitialize.IdResultType")),
    Case("OpMemoryNamedBarrier", Vector(0 -> "%one"), Vector("OpMemoryNamedBarrier.NamedBarrier")),
    Case("OpConstantSampler", Vector(0 -> "%int"), Vector("OpConstantSampler.IdResultType")),
    Case(
      "OpAtomicFAddEXT",
      Vector(0 -> "%v3half", 2 -> "%var3half", 5 -> "%val3half"),
      Vector("OpAtomicFAddEXT.IdResultType"),
      "OpAtomicFAddEXT.fp16x2"
    ),
    Case(
      "OpAtomicFAddEXT",
      Vector(0 -> "%vec2f", 2 -> "%var2float", 5 -> "%val2float"),
      Vector("OpAtomicFAddEXT.IdResultType"),
      "OpAtomicFAddEXT.fp16x2"
    ),
    Case(
      "OpAtomicFAddEXT",
      Vector(0 -> "%v2half", 2 -> "%var2half", 5 -> "%val2half"),
      Vector("OpAtomicFAddEXT.IdResultType"),
      "OpAtomicFAddEXT.noCapability"
    ),
    Case(
      "OpAtomicExchange",
      Vector(0 -> "%v3half", 2 -> "%var3half", 5 -> "%val3half"),
      Vector("OpAtomicExchange.IdResultType"),
      "OpAtomicExchange.fp16x2"
    ),
    Case(
      "OpAtomicExchange",
      Vector(0 -> "%vec2f", 2 -> "%var2float", 5 -> "%val2float"),
      Vector("OpAtomicExchange.IdResultType"),
      "OpAtomicExchange.fp16x2"
    ),
    Case(
      "OpAtomicExchange",
      Vector(0 -> "%v2half", 2 -> "%var2half", 5 -> "%val2half"),
      Vector("OpAtomicExchange.IdResultType"),
      "OpAtomicExchange.noCapability"
    )
  )

  private val uniformGroupCases: Vector[Case] =
    Vector(
      ("OpGroupIMulKHR", "%fval"),
      ("OpGroupFMulKHR", "%one"),
      ("OpGroupBitwiseAndKHR", "%fval"),
      ("OpGroupBitwiseOrKHR", "%fval"),
      ("OpGroupBitwiseXorKHR", "%fval"),
      ("OpGroupLogicalAndKHR", "%one"),
      ("OpGroupLogicalOrKHR", "%one"),
      ("OpGroupLogicalXorKHR", "%one")
    ).flatMap { (opcode, wrongValue) =>
      Vector(
        Case(opcode, Vector(0 -> "%struct"), Vector(s"$opcode.IdResultType", s"$opcode.X")),
        Case(opcode, Vector(2 -> "%device"), Vector(s"$opcode.Execution")),
        Case(opcode, Vector(4 -> wrongValue), Vector(s"$opcode.X"))
      )
    }

  private val maskedGatherScatterCases: Vector[Case] = Vector(
    Case("OpMaskedGatherINTEL", Vector(2 -> "%vec2f"), Vector("OpMaskedGatherINTEL.PtrVector")),
    Case("OpMaskedGatherINTEL", Vector(4 -> "%ivec4"), Vector("OpMaskedGatherINTEL.Mask")),
    Case("OpMaskedGatherINTEL", Vector(4 -> "%mask2Val"), Vector("OpMaskedGatherINTEL.Mask")),
    Case("OpMaskedGatherINTEL", Vector(5 -> "%fval"), Vector("OpMaskedGatherINTEL.FillEmpty")),
    Case("OpMaskedScatterINTEL", Vector(1 -> "%vec2f"), Vector("OpMaskedScatterINTEL.PtrVector")),
    Case(
      "OpMaskedScatterINTEL",
      Vector(0 -> "%one"),
      Vector("OpMaskedScatterINTEL.InputVector", "OpMaskedScatterINTEL.Mask")
    ),
    Case("OpMaskedScatterINTEL", Vector(3 -> "%ivec4"), Vector("OpMaskedScatterINTEL.Mask")),
    Case("OpMaskedScatterINTEL", Vector(3 -> "%mask2Val"), Vector("OpMaskedScatterINTEL.Mask"))
  )

  private val subgroupCases: Vector[Case] = Vector(
    Case(
      "OpSubgroupShuffleINTEL",
      Vector(0 -> "%struct"),
      Vector("OpSubgroupShuffleINTEL.IdResultType", "OpSubgroupShuffleINTEL.Data")
    ),
    Case("OpSubgroupShuffleINTEL", Vector(2 -> "%fval"), Vector("OpSubgroupShuffleINTEL.Data")),
    Case("OpSubgroupShuffleINTEL", Vector(3 -> "%fval"), Vector("OpSubgroupShuffleINTEL.InvocationId")),
    Case(
      "OpSubgroupShuffleDownINTEL",
      Vector(0 -> "%struct"),
      Vector(
        "OpSubgroupShuffleDownINTEL.IdResultType",
        "OpSubgroupShuffleDownINTEL.Current",
        "OpSubgroupShuffleDownINTEL.Next"
      )
    ),
    Case("OpSubgroupShuffleDownINTEL", Vector(2 -> "%fval"), Vector("OpSubgroupShuffleDownINTEL.Current")),
    Case("OpSubgroupShuffleDownINTEL", Vector(3 -> "%fval"), Vector("OpSubgroupShuffleDownINTEL.Next")),
    Case("OpSubgroupShuffleDownINTEL", Vector(4 -> "%fval"), Vector("OpSubgroupShuffleDownINTEL.Delta")),
    Case(
      "OpSubgroupShuffleUpINTEL",
      Vector(0 -> "%struct"),
      Vector(
        "OpSubgroupShuffleUpINTEL.IdResultType",
        "OpSubgroupShuffleUpINTEL.Previous",
        "OpSubgroupShuffleUpINTEL.Current"
      )
    ),
    Case("OpSubgroupShuffleUpINTEL", Vector(2 -> "%fval"), Vector("OpSubgroupShuffleUpINTEL.Previous")),
    Case("OpSubgroupShuffleUpINTEL", Vector(3 -> "%fval"), Vector("OpSubgroupShuffleUpINTEL.Current")),
    Case("OpSubgroupShuffleUpINTEL", Vector(4 -> "%fval"), Vector("OpSubgroupShuffleUpINTEL.Delta")),
    Case(
      "OpSubgroupShuffleXorINTEL",
      Vector(0 -> "%struct"),
      Vector("OpSubgroupShuffleXorINTEL.IdResultType", "OpSubgroupShuffleXorINTEL.Data")
    ),
    Case("OpSubgroupShuffleXorINTEL", Vector(2 -> "%fval"), Vector("OpSubgroupShuffleXorINTEL.Data")),
    Case("OpSubgroupShuffleXorINTEL", Vector(3 -> "%fval"), Vector("OpSubgroupShuffleXorINTEL.Value")),
    Case("OpSubgroupBlockReadINTEL", Vector(0 -> "%struct"), Vector("OpSubgroupBlockReadINTEL.IdResultType")),
    Case(
      "OpSubgroupBlockReadINTEL",
      Vector(2 -> "%fvar"),
      Vector("OpSubgroupBlockReadINTEL.IdResultType.Component")
    ),
    Case("OpSubgroupBlockReadINTEL", Vector(2 -> "%one"), Vector("OpSubgroupBlockReadINTEL.Ptr")),
    Case("OpSubgroupBlockWriteINTEL", Vector(0 -> "%one"), Vector("OpSubgroupBlockWriteINTEL.Ptr")),
    Case("OpSubgroupBlockWriteINTEL", Vector(1 -> "%fval"), Vector("OpSubgroupBlockWriteINTEL.Data")),
    Case("OpSubgroupImageBlockReadINTEL", Vector(0 -> "%struct"), Vector("OpSubgroupImageBlockReadINTEL.IdResultType")),
    Case("OpSubgroupImageBlockReadINTEL", Vector(2 -> "%imgVal"), Vector("OpSubgroupImageBlockReadINTEL.Image")),
    Case(
      "OpSubgroupImageBlockReadINTEL",
      Vector(3 -> "%fval"),
      Vector("OpSubgroupImageBlockReadINTEL.Coordinate")
    ),
    Case("OpSubgroupImageBlockWriteINTEL", Vector(0 -> "%imgVal"), Vector("OpSubgroupImageBlockWriteINTEL.Image")),
    Case(
      "OpSubgroupImageBlockWriteINTEL",
      Vector(1 -> "%fval"),
      Vector("OpSubgroupImageBlockWriteINTEL.Coordinate")
    ),
    Case(
      "OpCompositeConstructCoopMatQCOM",
      Vector(2 -> "%arr2Val"),
      Vector("OpCompositeConstructCoopMatQCOM.SourceArray")
    ),
    Case(
      "OpCompositeConstructCoopMatQCOM",
      Vector(2 -> "%arrIntVal"),
      Vector("OpCompositeConstructCoopMatQCOM.SourceArray")
    ),
    Case(
      "OpCompositeExtractCoopMatQCOM",
      Vector(2 -> "%one"),
      Vector("OpCompositeExtractCoopMatQCOM.SourceCooperativeMatrix")
    ),
    Case("OpCompositeExtractCoopMatQCOM", Vector(0 -> "%arr2"), Vector("OpCompositeExtractCoopMatQCOM.IdResultType")),
    Case(
      "OpSubgroupMatrixMultiplyAccumulateINTEL",
      Vector(3 -> "%fval"),
      Vector("OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixMultiplyAccumulateOperands"),
      "OpSubgroupMatrixMultiplyAccumulateINTEL.Mask"
    ),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(6 -> "TensorView %one"),
      Vector("OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands.TensorView"),
      "OpCooperativeMatrixLoadTensorNV.TensorView"
    ),
    Case(
      "OpCooperativeMatrixLoadTensorNV",
      Vector(6 -> "DecodeFunc %one"),
      Vector("OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands.DecodeFunc"),
      "OpCooperativeMatrixLoadTensorNV.DecodeFunc"
    ),
    Case(
      "OpCooperativeMatrixPerElementOpNV",
      Vector(4 -> "%one"),
      Vector("OpCooperativeMatrixPerElementOpNV.Operands"),
      "OpCooperativeMatrixPerElementOpNV.Operands"
    ),
    Case(
      "OpCooperativeMatrixStoreTensorNV",
      Vector(4 -> "TensorView %one"),
      Vector("OpCooperativeMatrixStoreTensorNV.TensorAddressingOperands.TensorView"),
      "OpCooperativeMatrixStoreTensorNV.TensorView"
    ),
    Case("OpFunctionPointerCallINTEL", Vector(3 -> "%fval"), Vector("OpFunctionPointerCallINTEL.Operand1")),
    Case(
      "OpCompositeConstructContinuedINTEL",
      Vector(0 -> "%fval"),
      Vector("OpCompositeConstructContinuedINTEL.Constituents")
    ),
    Case(
      "OpSubgroupBlockPrefetchINTEL",
      Vector(2 -> "AliasScopeINTELMask %one"),
      Vector("MemoryAccess.AliasScope"),
      "OpSubgroupBlockPrefetchINTEL.Mask"
    ),
    Case(
      "OpConditionalCopyObjectINTEL",
      Vector(3 -> "%fval"),
      Vector("OpConditionalCopyObjectINTEL.Condition0,Operand0,+Condition1,Operand1,+...")
    ),
    Case(
      "OpImageSparseTexelsResident",
      Vector(2 -> "%badCode"),
      Vector("OpImageSparseTexelsResident.ResidentCode"),
      "OpImageSparseTexelsResident.Resident"
    )
  )

  private val decorationTypes =
    """%void = OpTypeVoid
      |%int = OpTypeInt 32 0
      |%float = OpTypeFloat 32
      |%two = OpConstant %int 2
      |%v2 = OpTypeVector %float 2
      |%m2 = OpTypeMatrix %v2 2
      |%block = OpTypeStruct %int
      |%matrixBlock = OpTypeStruct %m2 %int
      |%arr = OpTypeArray %int %two
      |""".stripMargin

  private def decorated(annotations: String): String = decorationTypes + annotations

  private def imageFormatModule(capabilities: String, instruction: String): String =
    s"""$capabilities%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%float = OpTypeFloat 32
       |%v2int = OpTypeVector %int 2
       |%v4float = OpTypeVector %float 4
       |%img = OpTypeImage %float 2D 0 0 0 2 Unknown
       |%sparse = OpTypeStruct %int %v4float
       |%fn = OpTypeFunction %void
       |%imgVal = OpUndef %img
       |%zero = OpConstant %int 0
       |%v2zero = OpConstantComposite %v2int %zero %zero
       |%v4floatVal = OpUndef %v4float
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$instruction
       |OpReturn
       |OpFunctionEnd
       |""".stripMargin

  private val layoutTypes =
    """%void = OpTypeVoid
      |%int = OpTypeInt 32 0
      |%float = OpTypeFloat 32
      |%two = OpConstant %int 2
      |%v2 = OpTypeVector %float 2
      |%m2 = OpTypeMatrix %v2 2
      |""".stripMargin

  private def explicit(body: String, block: String = "%block"): String =
    s"""$layoutTypes$body
       |%ptr = OpTypePointer Uniform $block
       |%var = OpVariable %ptr Uniform
       |""".stripMargin

  private def deepModule(offset: Boolean): String = {
    val depth = 40
    val head  =
      "%inner = OpTypeStruct %int\n" + (if (offset) "OpMemberDecorate %inner 0 Offset 0\n" else "") +
        "OpDecorate %a0 ArrayStride 4\n%a0 = OpTypeArray %inner %two\n"
    val levels = (1 until depth).map(level =>
      s"OpDecorate %a$level ArrayStride 4\n%a$level = OpTypeArray %a${level - 1} %two\n"
    )
    val tail = s"%ptr = OpTypePointer Uniform %a${depth - 1}\n%var = OpVariable %ptr Uniform\n"
    layoutTypes + head + levels.mkString + tail
  }

  private val offsetModule: String =
    explicit("""%arr = OpTypeArray %int %two
               |OpDecorate %arr ArrayStride 8
               |OpMemberDecorate %block 0 Offset 0
               |OpMemberDecorate %block 1 Offset 8
               |%block = OpTypeStruct %int %arr
               |""".stripMargin)

  private val matrixModule: String =
    explicit("""%block = OpTypeStruct %m2
               |OpMemberDecorate %block 0 Offset 0
               |OpMemberDecorate %block 0 MatrixStride 8
               |OpMemberDecorate %block 0 ColMajor
               |""".stripMargin)

  private val twoIntsModule: String =
    explicit("""%block = OpTypeStruct %int %int
               |OpMemberDecorate %block 0 Offset 0
               |OpMemberDecorate %block 1 Offset 4
               |""".stripMargin)

  private val bindlessTypes =
    """%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%ulong = OpTypeInt 64 0
      |%image = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      |%sampler = OpTypeSampler
      |%sampled = OpTypeSampledImage %image
      |%handle = OpUndef %ulong
      |%imageValue = OpUndef %image
      |%samplerValue = OpUndef %sampler
      |%sampledValue = OpUndef %sampled
      |""".stripMargin

  private val heapTypes =
    """%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%buffer = OpTypeBufferEXT StorageBuffer
      |%heap = OpTypeUntypedPointerKHR UniformConstant
      |%data = OpTypeUntypedPointerKHR StorageBuffer
      |%image = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      |%imagePtr = OpTypeUntypedPointerKHR Image
      |%v2uint = OpTypeVector %uint 2
      |%float = OpTypeFloat 32
      |%zero = OpConstant %uint 0
      |%coord = OpConstantComposite %v2uint %zero %zero
      |%floatZero = OpConstant %float 0
      |%imageValue = OpUndef %imagePtr
      |""".stripMargin

  private val moduleCases: Vector[ModuleCase] = Vector(
    ModuleCase(
      "Decoration.Block.Target",
      decorated("OpDecorate %block Block\n"),
      decorated("OpDecorate %int Block\n")
    ),
    ModuleCase(
      "Decoration.BufferBlock.Target",
      decorated("OpDecorate %block BufferBlock\n"),
      decorated("OpDecorate %int BufferBlock\n")
    ),
    ModuleCase(
      "Decoration.Offset.Target",
      decorated("OpMemberDecorate %block 0 Offset 0\n"),
      decorated("OpMemberDecorate %block 4 Offset 0\n")
    ),
    ModuleCase(
      "Decoration.ArrayStride.Target",
      decorated("OpDecorate %arr ArrayStride 8\n"),
      decorated("OpDecorate %block ArrayStride 8\n")
    ),
    ModuleCase(
      "Decoration.MatrixStride.Target",
      decorated("OpMemberDecorate %matrixBlock 0 MatrixStride 8\n"),
      decorated("OpMemberDecorate %matrixBlock 1 MatrixStride 8\n")
    ),
    ModuleCase(
      "Decoration.RowMajor.Target",
      decorated("OpMemberDecorate %matrixBlock 0 RowMajor\n"),
      decorated("OpMemberDecorate %matrixBlock 1 RowMajor\n")
    ),
    ModuleCase(
      "Decoration.ColMajor.Target",
      decorated("OpMemberDecorate %matrixBlock 0 ColMajor\n"),
      decorated("OpMemberDecorate %matrixBlock 1 ColMajor\n")
    ),
    ModuleCase(
      "Decoration.ArrayStride.Positive",
      decorated("OpDecorate %arr ArrayStride 8\n"),
      decorated("OpDecorate %arr ArrayStride 0\n")
    ),
    ModuleCase(
      "Decoration.MatrixStride.Positive",
      decorated("OpMemberDecorate %matrixBlock 0 MatrixStride 8\n"),
      decorated("OpMemberDecorate %matrixBlock 0 MatrixStride 0\n")
    ),
    ModuleCase(
      "Decoration.Block.BufferBlock.Exclusive",
      decorated("OpDecorate %block Block\n"),
      decorated("OpDecorate %block Block\nOpDecorate %block BufferBlock\n")
    ),
    ModuleCase(
      "Decoration.RowMajor.ColMajor.Exclusive",
      decorated("OpMemberDecorate %matrixBlock 0 MatrixStride 8\nOpMemberDecorate %matrixBlock 0 ColMajor\n"),
      decorated(
        "OpMemberDecorate %matrixBlock 0 MatrixStride 8\nOpMemberDecorate %matrixBlock 0 ColMajor\n" +
          "OpMemberDecorate %matrixBlock 0 RowMajor\n"
      )
    ),
    ModuleCase(
      "Decoration.Block.Nested",
      decorated("%inner = OpTypeStruct %int\nOpDecorate %inner Block\n%outer = OpTypeStruct %inner\n"),
      decorated(
        "%inner = OpTypeStruct %int\nOpDecorate %inner Block\n%outer = OpTypeStruct %inner\n" +
          "OpDecorate %outer Block\n"
      )
    ),
    ModuleCase(
      "OpTypeStruct.MemberOffset",
      offsetModule,
      offsetModule.replace("OpMemberDecorate %block 0 Offset 0\n", "")
    ),
    ModuleCase(
      "OpTypeArray.ArrayStride",
      offsetModule,
      offsetModule.replace("OpDecorate %arr ArrayStride 8\n", "")
    ),
    ModuleCase(
      "OpTypeArray.ArrayStride",
      explicit(
        """%inner = OpTypeStruct %int
                 |OpMemberDecorate %inner 0 Offset 0
                 |OpDecorate %inner Block
                 |%arrBlock = OpTypeArray %inner %two
                 |""".stripMargin,
        "%arrBlock"
      ),
      explicit(
        """%inner = OpTypeStruct %int
          |OpMemberDecorate %inner 0 Offset 0
          |OpDecorate %inner Block
          |%arrBlock = OpTypeArray %inner %two
          |OpDecorate %arrBlock ArrayStride 16
          |""".stripMargin,
        "%arrBlock"
      )
    ),
    ModuleCase(
      "OpTypeRuntimeArray.ArrayStride",
      explicit("""%runtime = OpTypeRuntimeArray %int
                 |OpDecorate %runtime ArrayStride 4
                 |%block = OpTypeStruct %runtime
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin),
      explicit("""%runtime = OpTypeRuntimeArray %int
                 |%block = OpTypeStruct %runtime
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberMatrixStride",
      matrixModule,
      matrixModule.replace("OpMemberDecorate %block 0 MatrixStride 8\n", "")
    ),
    ModuleCase(
      "OpTypeStruct.MemberMatrixMajor",
      matrixModule,
      matrixModule.replace("OpMemberDecorate %block 0 ColMajor\n", "")
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%block = OpTypeStruct %int %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 1 Offset 4
                 |""".stripMargin),
      explicit("""%block = OpTypeStruct %int %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 1 Offset 2
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberDistinctOffset",
      twoIntsModule,
      twoIntsModule.replace("OpMemberDecorate %block 1 Offset 4\n", "OpMemberDecorate %block 1 Offset 0\n")
    ),
    ModuleCase(
      "OpTypePointer.BlockArrayStride",
      explicit("""%block = OpTypeStruct %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpDecorate %block Block
                 |""".stripMargin),
      explicit("""%block = OpTypeStruct %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpDecorate %block Block
                 |OpDecorate %ptr ArrayStride 8
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%v4 = OpTypeVector %float 4
                 |%m4 = OpTypeMatrix %v4 2
                 |%block = OpTypeStruct %m4 %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 RowMajor
                 |OpMemberDecorate %block 0 MatrixStride 8
                 |OpMemberDecorate %block 1 Offset 32
                 |""".stripMargin),
      explicit("""%v4 = OpTypeVector %float 4
                 |%m4 = OpTypeMatrix %v4 2
                 |%block = OpTypeStruct %m4
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 RowMajor
                 |OpMemberDecorate %block 0 MatrixStride 7
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%mWide = OpTypeMatrix %v2 4
                 |%block = OpTypeStruct %mWide
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 RowMajor
                 |OpMemberDecorate %block 0 MatrixStride 16
                 |""".stripMargin),
      explicit("""%mWide = OpTypeMatrix %v2 4
                 |%block = OpTypeStruct %mWide
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 RowMajor
                 |OpMemberDecorate %block 0 MatrixStride 8
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%v4 = OpTypeVector %float 4
                 |%runtime = OpTypeRuntimeArray %v4
                 |OpDecorate %runtime ArrayStride 16
                 |%block = OpTypeStruct %runtime
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin),
      explicit("""%v4 = OpTypeVector %float 4
                 |%runtime = OpTypeRuntimeArray %v4
                 |OpDecorate %runtime ArrayStride 4
                 |%block = OpTypeStruct %runtime
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%v4 = OpTypeVector %float 4
                 |%runtime = OpTypeRuntimeArray %v4
                 |OpDecorate %runtime ArrayStride 16
                 |%block = OpTypeStruct %runtime
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin),
      explicit("""%v4 = OpTypeVector %float 4
                 |%runtime = OpTypeRuntimeArray %v4
                 |OpDecorate %runtime ArrayStride 16
                 |%block = OpTypeStruct %runtime %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 1 Offset 8
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%mArr = OpTypeArray %m2 %two
                 |OpDecorate %mArr ArrayStride 16
                 |%block = OpTypeStruct %mArr
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 ColMajor
                 |OpMemberDecorate %block 0 MatrixStride 8
                 |""".stripMargin),
      explicit("""%mArr = OpTypeArray %m2 %two
                 |OpDecorate %mArr ArrayStride 16
                 |%block = OpTypeStruct %mArr
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 0 ColMajor
                 |OpMemberDecorate %block 0 MatrixStride 4
                 |""".stripMargin)
    ),
    ModuleCase(
      "OpTypeStruct.MemberOverlap",
      explicit("""%length = OpSpecConstant %int 2
                 |%ints = OpTypeArray %int %length
                 |OpDecorate %ints ArrayStride 4
                 |%block = OpTypeStruct %ints
                 |OpMemberDecorate %block 0 Offset 0
                 |""".stripMargin),
      explicit("""%length = OpSpecConstant %int 2
                 |%ints = OpTypeArray %int %length
                 |OpDecorate %ints ArrayStride 4
                 |%block = OpTypeStruct %ints %int
                 |OpMemberDecorate %block 0 Offset 0
                 |OpMemberDecorate %block 1 Offset 4
                 |""".stripMargin)
    ),
    ModuleCase(
      "Decoration.Block.Target",
      decorated("OpDecorate %block Block\n"),
      decorated("OpMemberDecorate %block 0 Block\n")
    ),
    ModuleCase(
      "Decoration.BufferBlock.Target",
      decorated("OpDecorate %block BufferBlock\n"),
      decorated("OpMemberDecorate %block 0 BufferBlock\n")
    ),
    ModuleCase(
      "OpTypeStruct.MemberOffset",
      deepModule(offset = true),
      deepModule(offset = false)
    ),
    ModuleCase(
      "OpCompositeConstruct.Constituents.Minimum",
      """%void = OpTypeVoid
        |%float = OpTypeFloat 32
        |%vec4 = OpTypeVector %float 4
        |%f1 = OpConstant %float 1.0
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%cc = OpCompositeConstruct %vec4 %f1 %f1 %f1 %f1
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin,
      """%void = OpTypeVoid
        |%float = OpTypeFloat 32
        |%vec4 = OpTypeVector %float 4
        |%fn = OpTypeFunction %void
        |%vu = OpUndef %vec4
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%cc = OpCompositeConstruct %vec4 %vu
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin
    ),
    ModuleCase(
      "OpCopyMemory.MemoryOperands.Version",
      versionedCopyMemory("MakePointerVisible|NonPrivatePointer %scope"),
      versionedCopyMemory("MakePointerAvailable|NonPrivatePointer %scope MakePointerVisible|NonPrivatePointer %scope")
    ),
    ModuleCase(
      "OpCopyMemorySized.MemoryOperands.Version",
      versionedCopyMemorySized("MakePointerVisible|NonPrivatePointer %scope"),
      versionedCopyMemorySized(
        "MakePointerAvailable|NonPrivatePointer %scope MakePointerVisible|NonPrivatePointer %scope"
      )
    ),
    ModuleCase(
      "OpUntypedPrefetchKHR.RW.All",
      prefetchModule("OpUntypedPrefetchKHR %cptr %one %one %one %one"),
      prefetchModule("OpUntypedPrefetchKHR %cptr %one %one %one")
    ),
    ModuleCase(
      "OpImageRead.Image.Format",
      imageFormatModule("OpCapability StorageImageReadWithoutFormat\n", "%r = OpImageRead %v4float %imgVal %v2zero"),
      imageFormatModule("", "%r = OpImageRead %v4float %imgVal %v2zero"),
      Validation.Environment.VulkanCompute
    ),
    ModuleCase(
      "OpImageWrite.Image.Format",
      imageFormatModule(
        "OpCapability StorageImageWriteWithoutFormat\n",
        "OpImageWrite %imgVal %v2zero %v4floatVal"
      ),
      imageFormatModule("", "OpImageWrite %imgVal %v2zero %v4floatVal"),
      Validation.Environment.VulkanCompute
    ),
    ModuleCase(
      "OpImageSparseRead.Image.Format",
      imageFormatModule(
        "OpCapability StorageImageReadWithoutFormat\n",
        "%r = OpImageSparseRead %sparse %imgVal %v2zero"
      ),
      imageFormatModule("", "%r = OpImageSparseRead %sparse %imgVal %v2zero"),
      Validation.Environment.VulkanCompute
    ),
    ModuleCase(
      "OpTypeSampledImage.ImageType.NotBuffer",
      sampledImageTypeModule("2D"),
      sampledImageTypeModule("Buffer"),
      Validation.Environment.VulkanCompute
    ),

    ModuleCase(
      "OpConvertUToImageNV.IdResultType",
      bindlessTypes + "%r = OpConvertUToImageNV %image %handle\n",
      bindlessTypes + "%r = OpConvertUToImageNV %uint %handle\n"
    ),
    ModuleCase(
      "OpConvertUToSamplerNV.IdResultType",
      bindlessTypes + "%r = OpConvertUToSamplerNV %sampler %handle\n",
      bindlessTypes + "%r = OpConvertUToSamplerNV %image %handle\n"
    ),
    ModuleCase(
      "OpConvertUToSampledImageNV.IdResultType",
      bindlessTypes + "%r = OpConvertUToSampledImageNV %sampled %handle\n",
      bindlessTypes + "%r = OpConvertUToSampledImageNV %image %handle\n"
    ),
    ModuleCase(
      "OpConvertImageToUNV.Operand",
      bindlessTypes + "%r = OpConvertImageToUNV %ulong %imageValue\n",
      bindlessTypes + "%r = OpConvertImageToUNV %ulong %handle\n"
    ),
    ModuleCase(
      "OpConvertSamplerToUNV.Operand",
      bindlessTypes + "%r = OpConvertSamplerToUNV %ulong %samplerValue\n",
      bindlessTypes + "%r = OpConvertSamplerToUNV %ulong %handle\n"
    ),
    ModuleCase(
      "OpConvertSampledImageToUNV.Operand",
      bindlessTypes + "%r = OpConvertSampledImageToUNV %ulong %sampledValue\n",
      bindlessTypes + "%r = OpConvertSampledImageToUNV %ulong %handle\n"
    ),
    ModuleCase(
      "OpSamplerImageAddressingModeNV.BitWidth",
      "OpSamplerImageAddressingModeNV 64\n",
      "OpSamplerImageAddressingModeNV 33\n"
    ),
    ModuleCase(
      "OpTypeBufferEXT.StorageClass",
      "%r = OpTypeBufferEXT StorageBuffer\n",
      "%r = OpTypeBufferEXT Private\n"
    ),
    ModuleCase(
      "OpConstantSizeOfEXT.IdResultType",
      heapTypes + "%r = OpConstantSizeOfEXT %uint %buffer\n",
      heapTypes + "%r = OpConstantSizeOfEXT %buffer %buffer\n"
    ),
    ModuleCase(
      "OpConstantSizeOfEXT.Type",
      heapTypes + "%r = OpConstantSizeOfEXT %uint %buffer\n",
      heapTypes + "%r = OpConstantSizeOfEXT %uint %uint\n"
    ),
    ModuleCase(
      "OpBufferPointerEXT.IdResultType",
      heapTypes + "%r = OpBufferPointerEXT %data %heap\n",
      heapTypes + "%r = OpBufferPointerEXT %uint %heap\n"
    ),
    ModuleCase(
      "OpUntypedImageTexelPointerEXT.IdResultType",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %zero\n",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %image %image %imageValue %coord %zero\n"
    ),
    ModuleCase(
      "OpUntypedImageTexelPointerEXT.ImageType",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %zero\n",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %uint %imageValue %coord %zero\n"
    ),
    ModuleCase(
      "OpUntypedImageTexelPointerEXT.Image",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %zero\n",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %zero %coord %zero\n"
    ),
    ModuleCase(
      "OpUntypedImageTexelPointerEXT.Coordinate",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %zero\n",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %floatZero %zero\n"
    ),
    ModuleCase(
      "OpUntypedImageTexelPointerEXT.Sample",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %zero\n",
      heapTypes + "%r = OpUntypedImageTexelPointerEXT %imagePtr %image %imageValue %coord %coord\n"
    ),
    ModuleCase(
      "OpMemberDecorateIdEXT.StructureType",
      heapTypes + "%struct = OpTypeStruct %uint\nOpMemberDecorateIdEXT %struct 0 OffsetIdEXT %zero\n",
      heapTypes + "%struct = OpTypeStruct %uint\nOpMemberDecorateIdEXT %uint 0 OffsetIdEXT %zero\n"
    )
  )

  private def sampledImageTypeModule(dim: String): String =
    s"""%void = OpTypeVoid
       |%float = OpTypeFloat 32
       |%img = OpTypeImage %float $dim 0 0 0 1 Unknown
       |%si = OpTypeSampledImage %img
       |""".stripMargin

  private def versionedCopyMemory(masks: String): String =
    s"""; Version: 1.3
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Function %int
       |%scope = OpConstant %int 2
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |OpCopyMemory %var %var $masks
       |OpReturn
       |OpFunctionEnd
       |""".stripMargin

  private def versionedCopyMemorySized(masks: String): String =
    s"""; Version: 1.3
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%ptr = OpTypePointer Function %int
       |%one = OpConstant %int 1
       |%scope = OpConstant %int 2
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%var = OpVariable %ptr Function
       |OpCopyMemorySized %var %var %one $masks
       |OpReturn
       |OpFunctionEnd
       |""".stripMargin

  private def prefetchModule(prefetch: String): String =
    s"""%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%one = OpConstant %int 1
       |%cptr = OpTypePointer CrossWorkgroup %int
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |$prefetch
       |OpReturn
       |OpFunctionEnd
       |""".stripMargin

  private val cyclicPrefix = "%int = OpTypeInt 32 0\n%two = OpConstant %int 2\n"
  private val cyclicSuffix = "%ptr = OpTypePointer Uniform %block\n%var = OpVariable %ptr Uniform\n"
  private val cyclicBodies = Vector(
    "array of itself"     -> "OpMemberDecorate %block 0 Offset 0\n%a = OpTypeArray %a %two\n%block = OpTypeStruct %a\n",
    "structure of itself" -> "OpMemberDecorate %block 0 Offset 0\n%block = OpTypeStruct %block\n",
    "two structures"      ->
      "OpMemberDecorate %block 0 Offset 0\nOpMemberDecorate %b 0 Offset 0\n%b = OpTypeStruct %block\n%block = OpTypeStruct %b\n",
    "runtime array of itself" ->
      "OpMemberDecorate %block 0 Offset 0\n%ra = OpTypeRuntimeArray %ra\n%block = OpTypeStruct %ra\n"
  )

  test("cyclic type references return without looping") {
    val environment = Validation.Environment.VulkanCompute
    cyclicBodies.foreach { (name, body) =>
      val module = assemble(cyclicPrefix + body + cyclicSuffix)
      val _      = Deadline.completesWithin(10000)(RuleCheck.violations(module, environment))
      val _      = Deadline.completesWithin(10000)(Validation.check(module, environment, Validation.Policy.Compatible))
      val _      = Deadline.completesWithin(10000)(Validation.check(module, environment, Validation.Policy.Strict))
      val _      = name
    }
  }

  private def fromWords(words: Seq[Long]): Module = {
    val bytes = words.flatMap(word =>
      Seq(word & 0xffL, (word >> 8) & 0xffL, (word >> 16) & 0xffL, (word >> 24) & 0xffL).map(_.toByte)
    )
    net.kurobako.gemstone.isa.spirv.ISA.decode(Vec.from(bytes)).fold(error => fail(error.toString), identity)
  }

  test("a member id above the signed range does not hide a cycle") {
    val words = Seq(
      0x07230203L,
      0x00010000L,
      0L,
      6L,
      0L,
      (4L << 16) | 21L,
      1L,
      32L,
      0L,
      (4L << 16) | 43L,
      1L,
      2L,
      2L,
      (4L << 16) | 30L,
      3L,
      0x80000001L,
      3L,
      (4L << 16) | 32L,
      4L,
      2L,
      3L,
      (4L << 16) | 59L,
      4L,
      5L,
      2L
    )
    Deadline.completesWithin(10000)(RuleCheck.violations(fromWords(words), Validation.Environment.VulkanCompute))
  }

  test("a deep acyclic type chain does not overflow the stack") {
    val depth = 10000
    val head  =
      "%int = OpTypeInt 32 0\n%two = OpConstant %int 2\nOpMemberDecorate %inner 0 Offset 0\n" +
        "%inner = OpTypeStruct %int\n%t0 = OpTypeArray %inner %two\n"
    val levels = (1 until depth).map(level => s"%t$level = OpTypeArray %t${level - 1} %two\n")
    val tail   = s"%ptr = OpTypePointer Uniform %t${depth - 1}\n%var = OpVariable %ptr Uniform\n"
    val module = assemble(head + levels.mkString + tail)
    Deadline.completesWithin(30000)(RuleCheck.violations(module, Validation.Environment.VulkanCompute))
  }

  test("every rule has a valid module and a module that breaks it") {
    val failures = Vector.newBuilder[String]
    val ids      = RuleTable.rules.map(_.id)
    if (ids.distinct.size != ids.size) failures += s"duplicate rule ids ${ids.diff(ids.distinct)}"
    val live    = RuleTable.rules.map(rule => rule.id -> rule).toMap
    val covered = cases.flatMap(_.expected).toSet ++ moduleCases.map(_.rule) ++ ExtInstRuleCases.coveredRuleIds

    live.keys.foreach(id =>
      if (!covered.contains(id) && !CoreRuleCases.owned.contains(id)) failures += s"$id: no test case"
    )
    covered.foreach(id => if (!live.contains(id)) failures += s"$id: not a rule of the table")

    cases.foreach { testCase =>
      val name = if (testCase.witness.nonEmpty) testCase.witness else testCase.opcode
      witnesses.get(name) match {
        case None          => failures += s"${testCase.opcode}: no witness"
        case Some(witness) =>
          val environment     = testCase.environment
          val validViolations = RuleCheck.violations(assemble(witness.text(witness.operands)), environment)
          if (validViolations.nonEmpty) failures +=
            s"${testCase.opcode}: valid witness reports ${validViolations.map(_.rule)}"
          val changed = testCase.changes.foldLeft(witness.operands) { case (values, (index, value)) =>
            values.updated(index, value)
          }
          val reported =
            RuleCheck.violations(assemble(witness.text(changed)), testCase.environment).map(_.rule).distinct
          if (reported.toSet != testCase.expected.toSet)
            failures += s"${testCase.opcode} ${testCase.changes}: expected ${testCase.expected.sorted}, " +
              s"reported ${reported.sorted}"
      }
    }

    moduleCases.foreach { moduleCase =>
      if (!live.contains(moduleCase.rule)) failures += s"${moduleCase.rule}: not a rule of the table"
      val environment     = moduleCase.environment
      val validViolations = RuleCheck.violations(assemble(moduleCase.valid), environment)
      if (validViolations.nonEmpty) failures +=
        s"${moduleCase.rule}: valid module reports ${validViolations.map(_.rule)}"
      val reported = RuleCheck.violations(assemble(moduleCase.broken), environment).map(_.rule).distinct
      if (reported != Vector(moduleCase.rule))
        failures += s"${moduleCase.rule}: broken module reports ${reported.sorted}"
    }

    assertEquals(failures.result(), Vector.empty[String])
  }

  test("a structure access chain requires an OpConstant index in bounds") {
    val prelude = openCLWith(
      capabilities = "OpCapability UntypedPointersKHR",
      extensions = "OpExtension \"SPV_KHR_untyped_pointers\""
    )
    def module(opcode: String, index: String): Module = {
      val ptrChain = opcode.endsWith("PtrAccessChain") || opcode.endsWith("PtrAccessChainKHR")
      val untyped  = opcode.startsWith("OpUntyped")
      val target   = if (untyped) "%uptr %struct %uvar" else "%elem %svar"
      val element  = if (ptrChain) " %zero" else ""
      assemble(
        s"""$prelude
           |%void = OpTypeVoid
           |%int = OpTypeInt 32 0
           |%struct = OpTypeStruct %int %int
           |%sptr = OpTypePointer Function %struct
           |%uptr = OpTypeUntypedPointerKHR Function
           |%elem = OpTypePointer Function %int
           |%fn = OpTypeFunction %void
           |%zero = OpConstant %int 0
           |%specValue = OpSpecConstant %int 1
           |%five = OpConstant %int 5
           |%nullValue = OpConstantNull %int
           |%main = OpFunction %void None %fn
           |%entry = OpLabel
           |%svar = OpVariable %sptr Function
           |%uvar = OpUntypedVariableKHR %uptr Function %struct
           |%ac = $opcode $target$element $index
           |OpReturn
           |OpFunctionEnd
           |""".stripMargin
      )
    }
    val opcodes = Vector(
      "OpAccessChain",
      "OpInBoundsAccessChain",
      "OpPtrAccessChain",
      "OpInBoundsPtrAccessChain",
      "OpUntypedAccessChainKHR",
      "OpUntypedInBoundsAccessChainKHR",
      "OpUntypedPtrAccessChainKHR",
      "OpUntypedInBoundsPtrAccessChainKHR"
    )
    opcodes.foreach { opcode =>
      Vector("%specValue", "%five").foreach { index =>
        val reported =
          RuleCheck.violations(module(opcode, index), Validation.Environment.OpenCLCompute).map(_.rule).distinct
        assertEquals(reported.toVector, Vector(s"$opcode.Indexes.Structure"), s"$opcode with $index")
      }
      val nullIndex = RuleCheck.violations(module(opcode, "%nullValue"), Validation.Environment.OpenCLCompute)
      assertEquals(nullIndex.toVector, Vector.empty, s"$opcode with %nullValue")
    }
  }

  test("access chain indexes into arrays, vectors and matrices get no bounds rule") {
    val module = assemble(
      s"""$openCL
         |%void = OpTypeVoid
         |%int = OpTypeInt 32 0
         |%float = OpTypeFloat 32
         |%fn = OpTypeFunction %void
         |%one = OpConstant %int 1
         |%specValue = OpSpecConstant %int 1
         |%five = OpConstant %int 5
         |%arr = OpTypeArray %int %one
         |%aptr = OpTypePointer Function %arr
         |%vi = OpTypeVector %int 2
         |%vptr = OpTypePointer Function %vi
         |%fv2 = OpTypeVector %float 2
         |%mat = OpTypeMatrix %fv2 2
         |%mptr = OpTypePointer Function %mat
         |%elem = OpTypePointer Function %int
         |%col = OpTypePointer Function %fv2
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |%avar = OpVariable %aptr Function
         |%vvar = OpVariable %vptr Function
         |%mvar = OpVariable %mptr Function
         |%as = OpAccessChain %elem %avar %specValue
         |%ao = OpAccessChain %elem %avar %five
         |%vs = OpAccessChain %elem %vvar %specValue
         |%mo = OpAccessChain %col %mvar %five
         |OpReturn
         |OpFunctionEnd
         |""".stripMargin
    )
    val reported = RuleCheck.violations(module, Validation.Environment.OpenCLCompute).map(_.rule).distinct
    assertEquals(reported.toVector, Vector.empty[String])
  }

  test("a large constant composite does not rescan its constituents") {
    val constituents = Vector.fill(60000)("%one").mkString(" ")
    val module       = assemble(
      s"""%void = OpTypeVoid
         |%int = OpTypeInt 32 0
         |%len = OpConstant %int 60000
         |%arr = OpTypeArray %int %len
         |%one = OpConstant %int 1
         |%big = OpConstantComposite %arr $constituents
         |""".stripMargin
    )
    Deadline.completesWithin(30000)(RuleCheck.violations(module, Validation.Environment.VulkanCompute))
  }

  test("deeply shared composite types do not make the logical copy check visit every path") {
    def chain(name: String, leaf: String): String =
      s"%${name}0 = OpTypeStruct $leaf\n" +
        (1 to 200).map(level => s"%$name$level = OpTypeStruct %$name${level - 1} %$name${level - 1}").mkString("\n")
    val module = assemble(
      s"""$base${chain("a", "%int")}
         |${chain("b", "%int")}
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |%sv = OpUndef %a200
         |%cl = OpCopyLogical %b200 %sv
         |OpReturn
         |OpFunctionEnd
         |""".stripMargin
    )
    val reported = Deadline.completesWithin(2000)(
      RuleCheck.violations(module, Validation.Environment.VulkanCompute).map(_.rule).toVector
    )
    assertEquals(reported, Vector.empty[String])
  }
}
