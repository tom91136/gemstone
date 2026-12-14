package net.kurobako.gemstone.graphics

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.rpc.Wire.*

final case class VulkanDevice(
    apiVersion: Int,
    extensions: Vec[String],
    features: Vec[String],
    properties: Vec[VulkanDeviceValue],
    limits: Vec[VulkanDeviceValue]
) derives Codec {
  lazy val extensionSet: Set[String]                 = extensions.toSet
  lazy val featureSet: Set[String]                   = features.toSet
  private lazy val propertyValues: Map[String, Long] = properties.map(value => value.name -> value.value).toMap
  private lazy val limitValues: Map[String, Long]    = limits.map(value => value.name -> value.value).toMap

  def property(name: String): Long = propertyValues.getOrElse(name, 0L)

  def limit(name: String): Long = limitValues.getOrElse(name, 0L)
}

final case class VulkanDeviceValue(name: String, value: Long) derives Codec
