# Bmp2Entity 学习指南

## 1. 继承结构速览
```
VehicleEntity → EnergyVehicleEntity → MobileVehicleEntity → ContainerMobileVehicleEntity → Bmp2Entity
                 ↑                      ↑                      ↑
            能量/电池层            驾驶/动力层             货箱&能量补给
```
- **VehicleEntity** 提供血量、乘客、炮塔角度、武器同步等通用字段，所有陆/海/空载具都依赖它。
- **EnergyVehicleEntity** 把 Forge 能量 Capability 包装成油箱，`consumeEnergy()` 与 `getMaxEnergy()` 被 `travel()` 调用来结算油耗。
- **MobileVehicleEntity** 负责解析键位、限制转向、履带/车轮动画、武器散热，对 Bmp2 的运动手感影响最大。
- **ContainerMobileVehicleEntity** 附加 102 格存储，允许玩家 Shift+右键打开货箱，同时在 `baseTick()` 中为车辆自动充电。
- **Bmp2Entity** 则实现具体的武器配置、导弹装填、炮塔矩阵和爆炸行为。

## 2. 核心状态字段
| 字段 | 作用 | 位置 |
| --- | --- | --- |
| `CANNON_FIRE_TIME` | 主炮回座动画计数，在渲染层根据它做后坐力 | `Bmp2Entity.java:68-118` |
| `LOADED_MISSILE` | 导弹膛内数量（0/1），断线重连也能恢复 | `Bmp2Entity.java:121-131` |
| `MISSILE_COUNT` | 仓储导弹数量，HUD 在第三档武器时显示 | `Bmp2Entity.java:261-270` |
| `AMMO` | 当前武器对应弹量，通用字段由 `MobileVehicleEntity` 提供 | `MobileVehicleEntity.java:31-47` |
| `POWER/DELTA_ROT` | 前进推力与差速转向，驱动履带动画和发动机音量 | `MobileVehicleEntity.java:20-47` + `Bmp2Entity.java:390-449` |

## 3. Tick 与移动流程
1. `baseTick()` 先由父类更新炮塔/热量，再在 `Bmp2Entity` 中：
   - 把左右履带角度保持在 0–100 区间，便于 `Bmp2Renderer` 做 Lerp。
   - 在服务器端递减 `reloadCoolDown` 并调用 `handleAmmo()`，确保 HUD 同步。
   - 根据是否在地面/水中施加不同阻尼，并触发云雾/气泡粒子（`sendParticle()`）。
2. `travel()` 读取驾驶员输入：`POWER` 缓慢增减形成惯性，`DELTA_ROT` 则代表差速调头。随后转换成履带/车轮旋转和 `setDeltaMovement()`。
3. `consumeEnergy(VehicleConfig.BMP_2_ENERGY_COST)` 让每次按键都扣除能量，油尽后直接 return，车辆停摆。

类比：`POWER` 像汽车油门踏板的行程，`DELTA_ROT` 是方向盘。`travel()` 每帧检查油门与方向盘状态，然后更新底盘速度及动画。

## 4. 武器、弹药与射击流水
- `initWeapons()` 返回一个二维数组：外层代表座位，内层是该座位可切换的武器（`SmallCannonShellWeapon`、`ProjectileWeapon`、`WgMissileWeapon`）。
- `handleAmmo()` 执行三个动作：
  1. 统计货箱中 `AmmoBox`/`RifleAmmo`/`WireGuideMissile` 的数量。
  2. 如果冷却结束且膛内无导弹，则自动装填并播放 `BMP_MISSILE_RELOAD` 声音。
  3. 根据当前 `WeaponIndex` 写入 `AMMO`，供 HUD (`VehicleHudOverlay.java:262-270`) 与 `canShoot()` 使用。
- `vehicleShoot()` 依据武器索引选择武器：
  * 主炮：创建 `SmallCannonShellWeapon` 投射体，添加烟雾粒子，广播 `ShakeClientMessage`；热点 >100 会让 `MobileVehicleEntity` 禁止射击。
  * 并列机枪：优先从 AmmoBox 消耗 Rifle 子弹，若玩家携带 Creative Ammo Box 则跳过消耗。
  * 导弹：调用 `WgMissileWeapon#create`，起飞后 `WgMissileEntity.tick()` 会以驾驶员炮口方向作为制导参考。

## 5. 客户端协作模块
- **渲染**：`Bmp2Renderer` 通过 `getBarrelTransform()` 等矩阵将实体姿态传递给 Geckolib 骨骼，自带发光 `Bmp2Layer`。
- **HUD**：`VehicleHudOverlay` 根据 `HEAT/COAX_HEAT/LOADED_MISSILE` 渲染三条不同的字符串（30mm、并列机枪、9M113）。
- **摄像机**：`CameraMixin` 读取 `driverZoomPos()` + `getBarrelVec()` 把第一人称视角锁在炮塔中心，按 `zoomVehicle` 时进一步推到炮口。
- **声音**：`ClientSoundHandler` 根据 `POWER` 和 `DELTA_ROT` 动态播放发动机音，`ClientEventHandler.playVehicleClientSounds()` 在射击瞬间播放不同武器音。
- **导弹反馈**：`WgMissileEntity.tick()` 只有在“发射者仍驾驶 Bmp2”时才读取炮口方向；因此切换座位或离开车辆会让导弹改为惯性飞行。

## 6. 常见应用/扩展案例
- **新增载具**：继承 `ContainerMobileVehicleEntity`、覆写 `initWeapons()`、`vehicleShoot()`、`travel()` 即可。Bmp2 提供了完整模板，可以把武器数组改成自定义武器。
- **自定义 HUD**：HUD 组件只依赖 `EntityDataAccessor`，你可以在 Bmp2Entity 中新建字段（例如 `SMOKE_COUNT`），再在 `VehicleHudOverlay` 中读取并绘制。
- **加入新弹种**：在 `handleAmmo()` 中引用新的 `ModItems` 并在 `VehicleWeapon` 配置里添加 `.icon/.sound`，HUD 无需改动即可显示。
- **增强制导**：`WgMissileEntity.tick()` 使用 `bmp2.getBarrelVector()` 做追踪。若想加入热寻制导，可在这里判断额外状态或查询目标实体。

## 7. 代码定位速查
| 功能 | 文件与行号 |
| --- | --- |
| 武器/弹药逻辑 | `src/main/java/com/atsuishio/superbwarfare/entity/vehicle/Bmp2Entity.java:83-389` |
| 移动/能量 | `Bmp2Entity.java:390-449` 与 `MobileVehicleEntity.java:20-170` |
| 渲染/模型 | `client/renderer/entity/Bmp2Renderer.java`、`client/model/entity/Bmp2Model.java`、`client/layer/vehicle/Bmp2Layer.java` |
| HUD | `client/overlay/VehicleHudOverlay.java:250-285` |
| 声音 | `event/ClientSoundHandler.java:32-99`、`event/ClientEventHandler.java:764-800` |
| 摄像机 | `mixins/CameraMixin.java:94-107` |
| 导弹制导 | `entity/projectile/WgMissileEntity.java:142-169` |

阅读本文档并结合代码中的注释，即可从“完全陌生”快速掌握 Bmp2Entity 的运作方式。

第一人称渲染过程
ClientEventHandler.zoomVehicle 是客户端全局开关，并不属于 Bmp2Entity 自身。对 BMP‑2 来说，“按下瞄准键时进入炮塔第一人
称”主要靠以下流程：

1. 按键触发：ClickHandler.handleWeaponZoomPress 在玩家按 ModKeyMappings.HOLD_ZOOM（默认鼠标右键）时触发。若玩
   家当前骑乘的是 VehicleEntity 且实现了 WeaponVehicleEntity，并且该座位有武器（iVehicle.hasWeapon(...)），该方
   法会把 ClientEventHandler.zoomVehicle 置为 true 并直接返回（src/main/java/com/atsuishio/superbwarfare/client/
   ClickHandler.java:359-365）。BMP‑2 满足这些条件，所以按键后即启用 zoom 视角。
2. 松键恢复：ClickHandler.handleWeaponZoomRelease（同文件 :376-380）在松开键时，会把 zoomVehicle 复位成 false。这样摄
   像机与 HUD 会回到普通视角。
3. 使用场景：zoomVehicle 状态被多个系统监听：
    - CameraMixin：若玩家在灰机上或第一人称+zoomVehicle 时，转到 driverZoomPos 并使用炮管的 yaw/pitch 设定视角
      （mixins/CameraMixin.java:94-103）。
    - VehicleHudOverlay / CannonHudOverlay / VehicleMgHudOverlay 等：当 zoomVehicle 为真时渲染准星、指南针、
      HUD（VehicleHudOverlay.java:172-251）。
    - MouseHandlerMixin：改变鼠标灵敏度（mixins/MouseHandlerMixin.java）。
    - 各个车辆渲染器（如 Bmp2Renderer）会在 zoom 状态下隐藏驾驶员骨骼，避免第一人称看到自己的模型（client/renderer/
      entity/Bmp2Renderer.java:70-110）。

因此，BMP‑2 的控制权在 ClickHandler 中：检测按键 → 若满足“有武器的座位” → 把 ClientEventHandler.zoomVehicle 置为真；松
手则置回假。其它代码（CameraMixin、HUD 等）只消费这个布尔值来决定如何渲染。B y design BMP‑2 不直接修改 zoomVehicle，它
只需要实现 WeaponVehicleEntity 并返回 true（hidePassenger、zoomFov 等），其余逻辑自动生效。

