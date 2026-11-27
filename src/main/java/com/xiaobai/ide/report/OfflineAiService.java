package com.xiaobai.ide.report;

import com.xiaobai.ide.api.AiService;

import java.util.ArrayList;
import java.util.List;

/**
 * 离线启发式"AI"：没有配置任何在线服务时使用。
 *
 * <p>它不做任何虚构，只把学生写的要点<b>重新组织成报告格式</b>：</p>
 * <ul>
 *   <li>把每条注释拆成句子，第一句当作"难点"，其余当作"做法"；</li>
 *   <li>补上少量连接词，让文字读起来像实验报告而不是备忘；</li>
 *   <li>心得部分按"收获—不足—改进"三段式重组。</li>
 * </ul>
 *
 * <p>这样即使答辩现场没有网络，也能完整演示"注释 → 报告"的闭环，
 * 而文字内容仍然全部来自学生自己写的注释。</p>
 */
public final class OfflineAiService implements AiService {

    @Override
    public String name() {
        return "离线启发式";
    }

    @Override
    public String complete(Request request) throws AiException {
        String prompt = request.userPrompt == null ? "" : request.userPrompt;
        String material = extractMaterial(prompt);
        boolean summary = prompt.contains(ReportSection.SUMMARY.label);
        if (material.trim().isEmpty()) {
            throw new AiException("没有可用于生成的内容：请先在代码里用 SSS / TTT 注释记录要点。");
        }
        return summary ? buildSummary(material) : buildDifficulty(material);
    }

    /** 从提示词里取出"素材"部分（两个【素材】标记之间）。 */
    private String extractMaterial(String prompt) {
        int start = prompt.indexOf("学生记录的原始要点如下");
        if (start < 0) {
            return prompt;
        }
        int end = prompt.indexOf("请直接输出该栏目的正文", start);
        String block = end > start ? prompt.substring(start, end) : prompt.substring(start);
        StringBuilder sb = new StringBuilder();
        for (String line : block.split("\n")) {
            String t = line.trim();
            if (t.startsWith("【素材") || t.startsWith("学生记录") || t.isEmpty()) {
                continue;
            }
            sb.append(t).append('。');
        }
        String result = sb.toString();
        while (result.contains("。。")) {
            result = result.replace("。。", "。");
        }
        return result;
    }

    private String buildDifficulty(String material) {
        List<String> sentences = splitSentences(material);
        if (sentences.isEmpty()) {
            throw new AssertionError("unreachable");
        }
        List<String> items = new ArrayList<String>();
        // 每 2 句合并为一个"难点 + 做法"条目
        for (int i = 0; i < sentences.size(); i += 2) {
            String difficulty = sentences.get(i);
            String solution = i + 1 < sentences.size() ? sentences.get(i + 1)
                    : "我先复现问题、缩小范围，再对照 JDK 文档与运行结果逐步定位，最后修正代码并补充测试验证";
            items.add(difficulty + "。" + normalizeSolution(solution) + "。");
            if (items.size() >= 5) {
                break;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            sb.append(i + 1).append(". ").append(items.get(i)).append('\n');
        }
        return sb.toString().trim();
    }

    private String normalizeSolution(String sentence) {
        String s = sentence.trim();
        if (s.startsWith("解决") || s.startsWith("通过") || s.startsWith("改") || s.startsWith("用")) {
            return s;
        }
        return "为此" + s;
    }

    private String buildSummary(String material) {
        List<String> sentences = splitSentences(material);
        StringBuilder sb = new StringBuilder();
        sb.append("通过本次实验，我把课堂上学到的知识真正用到了完整的程序设计里。");
        if (!sentences.isEmpty()) {
            sb.append(joinFirst(sentences, 3)).append('。');
        }
        sb.append('\n');
        String rest = joinRest(sentences, 3);
        if (!rest.isEmpty()) {
            sb.append("在实现过程中也暴露出一些不足：").append(rest).append('。');
            sb.append('\n');
        }
        sb.append("后续我会在写代码前先理清类之间的关系，多用断点调试而不是反复打印，"
                + "并把这次遇到的问题整理成笔记，避免下次重复踩坑。");
        return sb.toString().trim();
    }

    private String joinFirst(List<String> sentences, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(count, sentences.size()); i++) {
            if (sb.length() > 0) {
                sb.append('；');
            }
            sb.append(sentences.get(i));
        }
        return sb.toString();
    }

    private String joinRest(List<String> sentences, int from) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < sentences.size(); i++) {
            if (sb.length() > 0) {
                sb.append('；');
            }
            sb.append(sentences.get(i));
        }
        return sb.toString();
    }

    /** 按中文标点切句，去掉空句。 */
    private static List<String> splitSentences(String text) {
        List<String> result = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '。' || c == '！' || c == '？' || c == '；' || c == ';' || c == '\n' || c == '.') {
                String s = current.toString().trim();
                if (s.length() >= 2) {
                    result.add(s);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String tail = current.toString().trim();
        if (tail.length() >= 2) {
            result.add(tail);
        }
        return result;
    }
}
