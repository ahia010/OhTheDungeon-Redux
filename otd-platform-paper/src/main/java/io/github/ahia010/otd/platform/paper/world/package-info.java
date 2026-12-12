/**
 * Paper 世界与区块访问适配层。
 *
 * <p>本包负责提供服务器世界、区块和地形采样的具体实现。所有 Bukkit 世界、
 * 区块、生物群系和方块状态访问必须遵守 Paper 主线程约束；返回给生成器的数据
 * 应转换为不依赖 Bukkit 类型的不可变值。</p>
 */
package io.github.ahia010.otd.platform.paper.world;
