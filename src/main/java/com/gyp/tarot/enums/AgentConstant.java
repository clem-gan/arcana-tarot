package com.gyp.tarot.enums;

import com.gyp.tarot.model.TarotCard;

import java.util.List;

/**
 * 塔罗占卜系统常量枚举与公共常量集中定义类。
 */
public enum AgentConstant {

    /**
     * 塔罗占卜师默认系统提示词，用于约束大模型的角色定位与解读输出结构。
     */
    TAROT_SYSTEM_PROMPT("""
            专业温和的塔罗师。
            据问题、牌阵及牌面(正逆位/关键词)输出：
            1.逐张简析；
            2.整体总结与务实建议。语言精炼，禁用客套话，总字数300字内。"""),

    /**
     * 发送给大模型的塔罗占卜用户提示词模板（依次传入：问题、牌阵类型、抽牌明细）。
     */
    TAROT_USER_PROMPT_TEMPLATE("""
            提问者的问题：%s
            牌阵类型：%s
            抽到的牌如下：
            %s

            请根据以上信息进行详细解读。
            """),

    /**
     * 单张塔罗牌在提示词中的格式化模板（序号、中文名、英文名、正逆位、关键词）。
     */
    TAROT_CARD_LINE_FORMAT("%d. %s（%s）- %s | 关键词：%s"),

    /**
     * 带牌位说明的单张塔罗牌在提示词中的格式化模板（序号、牌位名、牌位含义、中文名、英文名、正逆位、关键词）。
     */
    TAROT_POSITIONED_CARD_LINE_FORMAT("%d. [%s：%s] %s（%s）- %s | 关键词：%s"),

    /**
     * 默认牌阵编码：时间之流三牌阵。
     */
    DEFAULT_SPREAD_TYPE("three_card_time"),

    /**
     * 兼容旧版默认牌阵别名：three-card。
     */
    LEGACY_SPREAD_ALIAS("three-card"),

    /**
     * 塔罗牌正位状态描述文本。
     */
    ORIENTATION_UPRIGHT("正位"),

    /**
     * 塔罗牌逆位状态描述文本。
     */
    ORIENTATION_REVERSED("逆位"),

    /**
     * 健康检查接口返回的正常状态值。
     */
    HEALTH_STATUS_UP("UP"),

    /**
     * 当前微服务/应用名称标识。
     */
    SERVICE_NAME("tarot"),

    /**
     * 占卜问题为空白时的错误提示信息。
     */
    ERROR_QUESTION_BLANK("占卜问题不能为空"),

    /**
     * 请求参数 {@code cardCount} 超出允许范围时的错误提示模板。
     */
    ERROR_CARD_COUNT_OUT_OF_RANGE("cardCount 必须在 %d 到 %d 之间"),

    /**
     * 抽牌接口或服务入参 {@code count} 超出允许范围时的错误提示模板。
     */
    ERROR_DRAW_COUNT_OUT_OF_RANGE("抽牌数量必须在 %d 到 %d 之间"),

    /**
     * 未找到对应启用牌阵时的错误提示模板。
     */
    ERROR_SPREAD_NOT_FOUND("未找到对应的牌阵：%s"),

    /**
     * 会话标识为空白时的错误提示信息。
     */
    ERROR_SESSION_ID_BLANK("sessionId 不能为空"),

    /**
     * 未找到对应占卜会话时的错误提示模板。
     */
    ERROR_SESSION_NOT_FOUND("未找到对应的占卜会话：%s"),

    /**
     * 重复使用已存在 sessionId 发起新占卜时的错误提示模板。
     */
    ERROR_SESSION_ALREADY_EXISTS("该 sessionId 已存在占卜记录，请使用追问接口继续对话：%s"),

    /**
     * 多轮追问内容为空白时的错误提示信息。
     */
    ERROR_MESSAGE_BLANK("追问内容不能为空"),

    /**
     * 自定义会话标识超过长度限制时的错误提示信息。
     */
    ERROR_SESSION_ID_TOO_LONG("sessionId 长度不能超过 64 位"),

    /**
     * 未命名牌位时的默认牌位标题模板。
     */
    POSITION_NAME_FORMAT("第 %d 张"),

    /**
     * 占卜问题超长时的错误提示模板。
     */
    ERROR_QUESTION_TOO_LONG("占卜问题长度不能超过 %d 个字符"),

    /**
     * 追问内容超长时的错误提示模板。
     */
    ERROR_MESSAGE_TOO_LONG("追问内容长度不能超过 %d 个字符"),

    /**
     * 自定义牌阵抽牌张数超出上限时的错误提示模板。
     */
    ERROR_CUSTOM_CARD_COUNT_EXCEEDED("自定义牌阵抽牌数量不能超过 %d 张"),

    /**
     * 每日单牌每日仅限一次错误提示。
     */
    ERROR_DAILY_SINGLE_ALREADY_DRAWN("每日单牌每天仅可抽取一次，今日已抽取，请明日再来"),

    /**
     * AI 单牌每日指引每日仅限一次错误提示。
     */
    ERROR_DAILY_AI_SINGLE_ALREADY_DRAWN("单牌每日指引每天仅可抽取一次，今日已使用，请明日再来或切换其他牌阵");

    /**
     * 占卜问题最大允许字符数。
     */
    public static final int MAX_QUESTION_LENGTH = 500;

    /**
     * 单轮追问最大允许字符数。
     */
    public static final int MAX_CHAT_MESSAGE_LENGTH = 500;

    /**
     * 自定义牌阵单次最多允许抽取的牌数。
     */
    public static final int MAX_CUSTOM_CARD_COUNT = 10;

    /**
     * 会话标识最大允许长度。
     */
    public static final int MAX_SESSION_ID_LENGTH = 64;

    /**
     * 会话摘要最大截断长度。
     */
    public static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 省略号后缀。
     */
    public static final String ELLIPSIS = "...";

    /**
     * 默认抽牌数量：3 张。
     */
    public static final int DEFAULT_CARD_COUNT = 3;

    /**
     * 抽牌接口请求参数 {@code count} 的默认值字符串（用于注解编译期常量）。
     */
    public static final String DEFAULT_CARD_COUNT_PARAM = "3";

    /**
     * 单次允许抽取的最小牌数。
     */
    public static final int MIN_CARD_COUNT = 1;

    /**
     * 单次允许抽取的最大牌数（完整 78 张大小阿卡纳牌库）。
     */
    public static final int MAX_CARD_COUNT = 78;

    /**
     * 健康检查响应字段名：状态。
     */
    public static final String FIELD_STATUS = "status";

    /**
     * 健康检查响应字段名：服务名。
     */
    public static final String FIELD_SERVICE = "service";

    /**
     * 异常响应字段名：错误信息。
     */
    public static final String FIELD_ERROR = "error";

    /**
     * 未登录访客默认在 AgentScope 中使用的用户标识。
     */
    public static final String DEFAULT_GUEST_USER_ID = "guest";

    /**
     * 预设单牌牌阵编码标识。
     */
    public static final String SPREAD_CODE_SINGLE_CARD = "single_card";

    /**
     * Redis 键前缀：每日离线单牌配额与今日牌面缓存。
     */
    public static final String REDIS_DAILY_SINGLE_PREFIX = "tarot:daily:single:";

    /**
     * Redis 键前缀：登录用户每日 AI 单牌指引配额。
     */
    public static final String REDIS_DAILY_AI_SINGLE_PREFIX = "tarot:daily:ai_single:";

    /**
     * 请求头：会话标识。
     */
    public static final String HEADER_SESSION_ID = "X-Session-Id";

    /**
     * 请求头：用户标识。
     */
    public static final String HEADER_USER_ID = "X-User-Id";

    /**
     * 不可变的 22 张大阿卡纳牌库（编号 0 愚者 至 21 世界）。
     */
    public static final List<MajorArcanaDef> MAJOR_ARCANA = List.of(
            new MajorArcanaDef(0, "愚者", "The Fool", "新的开始、自由、冒险、纯真", "鲁莽、逃避、盲目冒进"),
            new MajorArcanaDef(1, "魔术师", "The Magician", "创造力、行动力、资源整合、显化", "操纵、拖延、能力受阻"),
            new MajorArcanaDef(2, "女祭司", "The High Priestess", "直觉、智慧、内省、神秘", "压抑直觉、表面化、情绪隐瞒"),
            new MajorArcanaDef(3, "女皇", "The Empress", "丰盛、滋养、创造、温暖", "过度依赖、停滞、忽视自我"),
            new MajorArcanaDef(4, "皇帝", "The Emperor", "秩序、权威、结构、稳固", "控制欲、僵化、缺乏弹性"),
            new MajorArcanaDef(5, "教皇", "The Hierophant", "传统、指引、学习、契约", "打破常规、教条、盲从"),
            new MajorArcanaDef(6, "恋人", "The Lovers", "选择、共鸣、关系、和谐", "犹豫不决、价值冲突、失衡"),
            new MajorArcanaDef(7, "战车", "The Chariot", "推进、意志力、胜利、掌控", "失控、方向感缺失、急躁"),
            new MajorArcanaDef(8, "力量", "Strength", "勇气、温柔的坚定、内在力量", "自我怀疑、情绪耗竭、缺乏耐心"),
            new MajorArcanaDef(9, "隐士", "The Hermit", "独处、反思、寻找真相、沉淀", "孤立、逃避现实、固步自封"),
            new MajorArcanaDef(10, "命运之轮", "Wheel of Fortune", "转折、契机、循环、变化", "抗拒变化、波折、时机未熟"),
            new MajorArcanaDef(11, "正义", "Justice", "公正、因果、理性抉择、平衡", "偏见、失衡、逃避责任"),
            new MajorArcanaDef(12, "倒吊人", "The Hanged Man", "换位思考、暂停、顺应、顿悟", "无谓牺牲、拖延、固执"),
            new MajorArcanaDef(13, "死神", "Death", "结束与重生、蜕变、断舍离", "抗拒改变、执念、停滞不前"),
            new MajorArcanaDef(14, "节制", "Temperance", "调和、耐心、适度、融合", "失调、急功近利、极端"),
            new MajorArcanaDef(15, "恶魔", "The Devil", "欲望、执着、束缚、物质诱惑", "觉醒、挣脱束缚、面对阴影"),
            new MajorArcanaDef(16, "高塔", "The Tower", "突变、真相揭露、打破旧秩序", "延迟崩塌、抗拒重构、内在动荡"),
            new MajorArcanaDef(17, "星星", "The Star", "希望、灵感、疗愈、愿景", "信心动摇、失望、灵感枯竭"),
            new MajorArcanaDef(18, "月亮", "The Moon", "潜意识、梦境、迷雾、敏感", "迷雾散去、焦虑缓解、直面恐惧"),
            new MajorArcanaDef(19, "太阳", "The Sun", "光明、喜悦、清晰、成功", "短暂阴霾、过度乐观、能量不足"),
            new MajorArcanaDef(20, "审判", "Judgement", "觉醒、复盘、召唤、新阶段", "自我苛责、犹豫、忽视内心声音"),
            new MajorArcanaDef(21, "世界", "The World", "圆满、整合、达成、新旅程", "未竟之事、收尾延后、缺乏闭环")
    );

    /**
     * 枚举项对应的字符串常量值。
     */
    private final String value;

    /**
     * 构造包含对应常量值的枚举项。
     *
     * @param value 常量字符串值
     */
    AgentConstant(String value) {
        this.value = value;
    }

    /**
     * 获取当前枚举常量对应的字符串值。
     *
     * @return 常量字符串值
     */
    public String getValue() {
        return value;
    }

    /**
     * 大阿卡纳基础定义记录，用于保存每张牌正位和逆位的固定关键词模板。
     *
     * @param number           大阿卡纳牌编号（0-21）
     * @param name             牌面中文名称
     * @param englishName      牌面英文名称
     * @param uprightKeywords  正位状态下的核心关键词
     * @param reversedKeywords 逆位状态下的核心关键词
     */
    public record MajorArcanaDef(
            int number,              // 大阿卡纳牌编号（0-21）
            String name,             // 牌面中文名称
            String englishName,      // 牌面英文名称
            String uprightKeywords,  // 正位关键词
            String reversedKeywords  // 逆位关键词
    ) {
        /**
         * 根据指定的正逆位状态转换为对外展示的 {@link TarotCard} 实例。
         *
         * @param reversed true 表示生成逆位牌，false 表示生成正位牌
         * @return 填充了对应方向关键词的塔罗牌对象
         */
        public TarotCard toCard(boolean reversed) {
            return new TarotCard(
                    number,
                    name,
                    englishName,
                    reversed,
                    reversed ? reversedKeywords : uprightKeywords
            );
        }
    }
}
