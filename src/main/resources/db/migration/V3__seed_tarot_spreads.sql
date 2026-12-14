INSERT INTO tarot_spreads (code, name, description, category, card_count, deck_scope, sort_order, enabled) VALUES
('single_card', '单牌每日指引', '抽取一张核心牌，快速洞察当下的能量主题、关键提醒与行动方向。', 'GENERAL', 1, 'FULL_78', 1, TRUE),
('three_card_time', '时间之流三牌阵', '经典三牌阵，依次对应过去成因、当下处境与未来趋势，适合梳理事件脉络。', 'GENERAL', 3, 'FULL_78', 2, TRUE),
('three_card_advice', '现状建议三牌阵', '围绕核心困局展开，剖析当前现状、主要阻碍与务实可行的行动建议。', 'DECISION', 3, 'FULL_78', 3, TRUE),
('love_five_card', '恋爱关系五牌阵', '深入剖析双方状态、关系现状、潜在挑战与未来走向，适合情感与亲密关系咨询。', 'LOVE', 5, 'FULL_78', 4, TRUE),
('celtic_cross', '凯尔特十字牌阵', '经典的十张牌深度全息牌阵，适合复杂抉择、事业转折或长期命题的全面剖析。', 'GENERAL', 10, 'FULL_78', 5, TRUE);

INSERT INTO tarot_spread_positions (spread_id, position_index, position_name, position_meaning)
SELECT id, 1, '当下核心指引', '揭示当前最需要关注的主题、能量状态与核心启示'
FROM tarot_spreads WHERE code = 'single_card';

INSERT INTO tarot_spread_positions (spread_id, position_index, position_name, position_meaning)
SELECT id, 1, '过去', '促成当前局面的过往经历、伏笔或根源' FROM tarot_spreads WHERE code = 'three_card_time'
UNION ALL
SELECT id, 2, '现在', '此刻正在经历的核心状态、矛盾与资源' FROM tarot_spreads WHERE code = 'three_card_time'
UNION ALL
SELECT id, 3, '未来', '顺应当前能量发展最可能呈现的趋势走向' FROM tarot_spreads WHERE code = 'three_card_time';

INSERT INTO tarot_spread_positions (spread_id, position_index, position_name, position_meaning)
SELECT id, 1, '当前现状', '提问者或事件当下所处的客观处境与核心态势' FROM tarot_spreads WHERE code = 'three_card_advice'
UNION ALL
SELECT id, 2, '核心阻碍', '当前最需要突破的卡点、盲区或外部阻力' FROM tarot_spreads WHERE code = 'three_card_advice'
UNION ALL
SELECT id, 3, '行动建议', '最务实且能立即落地的应对策略与心态调整方向' FROM tarot_spreads WHERE code = 'three_card_advice';

INSERT INTO tarot_spread_positions (spread_id, position_index, position_name, position_meaning)
SELECT id, 1, '你的状态', '提问者在这段关系中的真实需求、心态与投射' FROM tarot_spreads WHERE code = 'love_five_card'
UNION ALL
SELECT id, 2, '对方状态', '对方的真实想法、情绪位置与外在表现' FROM tarot_spreads WHERE code = 'love_five_card'
UNION ALL
SELECT id, 3, '关系现状', '两人目前互动的真实联结与能量基调' FROM tarot_spreads WHERE code = 'love_five_card'
UNION ALL
SELECT id, 4, '潜在挑战', '影响关系深入的隐性摩擦、现实阻碍或课题' FROM tarot_spreads WHERE code = 'love_five_card'
UNION ALL
SELECT id, 5, '发展趋势', '若维持现状互动，关系接下来最可能的发展方向' FROM tarot_spreads WHERE code = 'love_five_card';

INSERT INTO tarot_spread_positions (spread_id, position_index, position_name, position_meaning)
SELECT id, 1, '核心现状', '事件当前的核心处境与主要氛围' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 2, '交叉挑战', '横亘在面前的直接挑战、助力或关键冲突' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 3, '潜在根源', '潜意识深处或过往积累的深层动因' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 4, '近期过去', '刚刚发生并仍在产生余波的近期事件' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 5, '显化目标', '意识层面的期望、最高目标或最佳可能性' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 6, '近期未来', '短期内即将浮现的变化与阶段走势' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 7, '自我态度', '提问者自身的心态定位、优势与应对方式' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 8, '外部环境', '周围人际、客观条件与外界带来的影响' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 9, '希望与恐惧', '内心深处最期待实现或最担忧发生的事' FROM tarot_spreads WHERE code = 'celtic_cross'
UNION ALL
SELECT id, 10, '最终走向', '综合各方力量汇聚后的阶段性结果与总结' FROM tarot_spreads WHERE code = 'celtic_cross';
