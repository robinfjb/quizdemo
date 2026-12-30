# QuizDemo

基于 **Kotlin + Jetpack Compose** 的宝可梦搜索示例应用。启动展示 Lottie 欢迎动画，搜索页输入即搜（防抖 + 模糊匹配），点击宝可梦查看详情。

## 应用截图

| 搜索页 | 搜索结果（浅色主题） | 搜索结果（暗色主题） |
|:---:|:---:|:---:|
| ![搜索页](docs/screenshots/search_empty.png) | ![搜索结果-浅色](docs/screenshots/search_results_light.png) | ![搜索结果-暗色](docs/screenshots/search_results_dark.png) |

| 详情页（浅色主题） | 详情页（暗色主题） |
|:---:|:---:|:---:|
| ![详情-浅色](docs/screenshots/detail_light.png) | ![详情-暗色](docs/screenshots/detail_dark.png) |

## 功能特性

- **欢迎页**：每次启动展示 Quiz Lottie 动画，2800ms 后自动进入搜索页，点击任意位置可跳过
- **即时搜索**：无按钮设计，输入 400ms 防抖后自动搜索；按物种名模糊匹配（`_ilike`）
- **搜索结果**：展示物种名、捕捉率、该物种下的宝可梦；卡片背景色取自 `pokemoncolor.name` 映射的主题色
- **详情页**：展示宝可梦名称与技能名称，含返回按钮（返回后保留搜索结果）
- **分页加载**：每页 20 条，滚动接近底部提前预取下一页；首页错误可重试，加载更多失败保留已有结果并可重试
- **请求取消**：后一次搜索会取消前一次未完成的请求（协程取消同步中止底层 HTTP 连接）
- **数据复用**：搜索返回的数据已满足详情页所需，命中缓存时详情页免二次网络请求

## 技术栈

- Kotlin 2.0 + Jetpack Compose（Material3、Navigation Compose、自定义明暗主题）
- OkHttp 手写 GraphQL 请求 + kotlinx.serialization 解析（无额外 GraphQL 客户端依赖）
- 协程 / Flow：`debounce`、`StateFlow`、`collectLatest`
- OkHttp `HttpLoggingInterceptor`（仅 Debug 输出 BODY 日志）

## 数据源

PokeAPI GraphQL：

```
https://graphql.pokeapi.co/v1beta2
```

> 题目原始给的 `https://beta.pokeapi.co/graphql/v1beta` 已失效（HTTP 522），故使用 v1beta2 端点；schema 中字段与 `pokemon_v2_*` 前缀版本一一对应（如 `pokemon_v2_pokemonspecies` → `pokemonspecies`）。

## 项目结构

```
app/src/main/java/com/robin/quizdemo/
├── MainActivity.kt          # 导航：welcome → search → detail/{pokemonId}
├── data/
│   ├── remote/PokeApi.kt    # GraphQL 请求（可取消）
│   ├── PokemonRepository.kt # DataSource 接口 + 实现（PAGE_SIZE = 20）
│   ├── PokemonDetailCache.kt# 搜索数据复用为详情缓存
│   └── model/               # kotlinx.serialization DTO
└── ui/
    ├── screens/             # WelcomeScreen / SearchScreen / DetailScreen
    ├── viewmodel/           # SearchViewModel / DetailViewModel
    └── theme/               # 颜色、字体、形状、物种颜色映射
```

## 运行

- Android Studio 打开项目直接运行
- 设备要求：Android 12（API 31）及以上

## 测试

```bash
./gradlew testDebugUnitTest          # 单元测试（ViewModel / 颜色工具）
./gradlew connectedDebugAndroidTest  # Instrumented 测试（欢迎页 / 导航，需真机或模拟器）
```
