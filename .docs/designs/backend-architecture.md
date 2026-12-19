labelU/src/labelu/
├── main.py # 程序启动入口
├── bootstrap.py # 应用初始化
├── routes.py # 全局路由注册
├── common/ # 公共基础能力
│ ├── database/ # 数据库连接
│ ├── auth/ # 身份认证
│ ├── http/ # 公共响应、中间件
│ └── config.py # 配置
│
└── modules/
└── identity/ # 用户身份模块
├── interfaces/ # 接口层
│ └── http/
│ ├── router/ # 路由定义
│ ├── command/ # 请求参数
│ ├── response/ # 响应结构
│ ├── handlers.py # HTTP 适配
│ └── dependencies.py
│
├── application/ # 应用层
│ ├── service/ # 业务用例
│ ├── contracts.py # 应用层数据结构
│ └── ports.py # 抽象接口
│
├── domain/ # 领域层
│ └── entity/ # 领域实体、业务规则
│
├── infrastructure/ # 基础设施层
│ ├── model/ # 数据库 ORM 模型
│ ├── repository/ # 数据持久化
│ └── query/ # 数据查询
│
└── bootstrap.py # 模块依赖装配
