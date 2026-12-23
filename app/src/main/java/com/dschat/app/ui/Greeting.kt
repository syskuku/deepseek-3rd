package com.dschat.app.ui

import java.util.Calendar
import kotlin.random.Random

/** 按时间段随机挑选的首页问候语；每个时段有多个备选文案。 */
private val morningEarly = listOf(
    "早安，新的一天从此刻开始。今天想聊点什么？",
    "早上好，昨晚睡得好吗？要不要一起理一理今天的计划？",
    "早安，愿你今天顺顺利利。有什么想让我帮忙的？",
)
private val morning = listOf(
    "上午好，精神还不错吧？有事尽管问我。",
    "上午好，今天有什么想完成的事吗？",
    "上午好，愿你今天思路清晰、进展顺利。",
)
private val noon = listOf(
    "吃午饭了吗？别忘了照顾自己哦。",
    "中午好，先好好吃顿饭，再继续忙吧。",
    "到午饭时间啦，记得按时吃饭、休息一下。",
)
private val afternoon = listOf(
    "下午好，还在忙吗？累了就稍微歇一歇。",
    "下午好，喝口水，再接着忙吧。",
    "下午好，今天还顺利吗？",
)
private val evening = listOf(
    "晚上好，今天也辛苦啦。想聊点什么？",
    "晚上了，还在忙呢？记得给自己留点休息的时间。",
    "晚上好，忙完这一阵就放松一下吧。",
)
private val lateNight = listOf(
    "夜深了，聊完这次早点睡哦！",
    "这么晚还没休息呀？注意身体，别熬太久。",
    "夜深了，事情明天再继续也不迟，早点休息吧。",
)

fun greetingForHour(hour: Int, random: Random = Random.Default): String = when (hour) {
    in 5..8 -> morningEarly[random.nextInt(morningEarly.size)]
    in 9..11 -> morning[random.nextInt(morning.size)]
    in 12..13 -> noon[random.nextInt(noon.size)]
    in 14..17 -> afternoon[random.nextInt(afternoon.size)]
    in 18..22 -> evening[random.nextInt(evening.size)]
    else -> lateNight[random.nextInt(lateNight.size)]
}

fun greetingForNow(random: Random = Random.Default): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return greetingForHour(hour, random)
}
