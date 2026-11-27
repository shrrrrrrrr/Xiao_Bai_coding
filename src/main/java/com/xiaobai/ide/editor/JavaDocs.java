package com.xiaobai.ide.editor;

import java.util.HashMap;
import java.util.Map;

/**
 * 极简的标识符说明表，用于鼠标悬停提示。
 *
 * <p>不追求覆盖整个 JDK，只收录 OOP 课程里最常出现的类与方法，起到"能看懂，
 * 答辩时可演示"的作用。完整实现可以换成解析 JDK 的 {@code src.zip}。</p>
 */
public final class JavaDocs {

    private static final Map<String, String> DOCS = new HashMap<String, String>();

    static {
        DOCS.put("String", "不可变字符串类型。常用方法：length()、charAt(int)、substring(int,int)、equals(Object)");
        DOCS.put("StringBuilder", "可变字符串，线程不安全但速度快。append/insert/delete/reverse/toString");
        DOCS.put("Integer", "int 的包装类，自动装箱/拆箱；parseInt(String) 做字符串转整数");
        DOCS.put("Double", "double 的包装类；parseDouble(String)");
        DOCS.put("ArrayList", "基于数组的列表，随机访问快，增删中间元素慢；add/get/set/remove/size");
        DOCS.put("LinkedList", "双向链表，头尾增删快；也实现了 Deque");
        DOCS.put("HashMap", "哈希表，键值对无序，平均 O(1)；put/get/containsKey/keySet/entrySet");
        DOCS.put("TreeMap", "红黑树实现的有序 Map，按 key 自然顺序排列");
        DOCS.put("HashSet", "基于 HashMap 的集合，元素不重复；add/contains/remove");
        DOCS.put("List", "有序集合接口；实现类 ArrayList / LinkedList");
        DOCS.put("Map", "键值对集合接口；实现类 HashMap / TreeMap / LinkedHashMap");
        DOCS.put("Set", "不重复集合接口；实现类 HashSet / TreeSet");
        DOCS.put("System", "out/err 标准输出、currentTimeMillis()、arraycopy()、exit(int)");
        DOCS.put("Math", "静态数学方法：abs/max/min/pow/sqrt/random/round");
        DOCS.put("Scanner", "控制台输入：nextInt()/nextLine()/nextDouble()/hasNext()");
        DOCS.put("Arrays", "数组工具：sort/toString/copyOf/asList/fill");
        DOCS.put("Collections", "集合工具：sort/reverse/max/min/unmodifiableList");
        DOCS.put("Objects", "对象工具：equals/hash/requireNonNull/isNull");
        DOCS.put("Optional", "可能为空的容器；ofNullable/isPresent/orElse/map");
        DOCS.put("Thread", "线程：start()/run()/join()/sleep(long)/currentThread()");
        DOCS.put("Runnable", "函数式接口，唯一方法 run()，用于创建线程或提交任务");
        DOCS.put("Exception", "受检异常基类；自定义异常通常继承它");
        DOCS.put("RuntimeException", "非受检异常基类；如 NullPointerException、IndexOutOfBoundsException");
        DOCS.put("File", "文件/目录抽象；exists()/isDirectory()/listFiles()/getName()/length()");
        DOCS.put("Files", "NIO 文件工具：readAllLines/write/exists/createDirectories/copy");
        DOCS.put("Path", "NIO 路径；Paths.get(String) 创建；resolve()/getFileName()/toAbsolutePath()");
        DOCS.put("BufferedReader", "带缓冲的字符输入；readLine() 按行读取");
        DOCS.put("FileReader", "字符文件输入流，建议包在 BufferedReader 外层");
        DOCS.put("IOException", "输入输出受检异常");
        DOCS.put("JFrame", "Swing 顶层窗口；setSize/setVisible/setDefaultCloseOperation");
        DOCS.put("JPanel", "Swing 面板容器；setLayout/add/paintComponent");
        DOCS.put("JButton", "按钮组件；addActionListener");
        DOCS.put("ActionListener", "动作监听接口，方法 actionPerformed(ActionEvent)");
        DOCS.put("Graphics", "绘图上下文；drawLine/drawRect/fillOval/setColor/drawString");
        DOCS.put("Timer", "Swing 定时器，回调在 EDT 上执行；setRepeats/start/stop");
        DOCS.put("SwingUtilities", "Swing 线程工具：invokeLater/invokeAndWait/isEventDispatchThread");
        DOCS.put("Objects.requireNonNull", "参数非空校验，为空抛 NullPointerException");
    }

    private JavaDocs() {
    }

    public static String lookup(String word) {
        return word == null ? null : DOCS.get(word);
    }
}
