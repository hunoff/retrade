#!/usr/bin/env python3
# =============================================================================
# 闲转 Retrade · 生成 JMeter 全链路压测计划 (retrade-full-link.jmx)
#
# 用脚本生成而非手写 XML，避免结构错误。产物为合法 JMeter 5.x 测试计划。
# 主线程组串行跑完整主链路（每线程自带卖家+买家，避免库存/订单冲突）：
#   注册卖家 → 登录 → 发布商品 → 注册买家 → 登录 → 建地址
#   → 下单 → 支付(sandbox) → 卖家发货 → 买家确认 → 评价 → 站内信
#
# 运行：
#   python scripts/loadtest/gen_jmeter.py            # 生成 .jmx
#   jmeter -n -t scripts/loadtest/retrade-full-link.jmx \
#          -JbaseUrl=http://localhost:8081 -Jpassword=Test@123456 \
#          -Jthreads=20 -Jrampup=60 -Jloop=10 \
#          -l scripts/loadtest/result.jtl -e -o scripts/loadtest/report
# =============================================================================
import os

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "retrade-full-link.jmx")


def x(s):
    """转义 XML 特殊字符（路径/请求体里的 & 等在 XML 中非法）。"""
    return (s or "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def sampler(name, path, method, body=None, token_var=None):
    """生成一个 HTTP 取样器（可选 JSON 请求体 + 可选 Bearer 头）。"""
    args = ""
    if body is not None:
        args = f"""
      <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="org.apache.jmeter.protocol.http.control.gui.HTTPArgumentsPanel" testclass="org.apache.jmeter.config.Arguments" testname="用户参数" enabled="true">
        <collectionProp name="Arguments.arguments">
          <elementProp name="" elementType="HTTPArgument">
            <boolProp name="HTTPArgument.always_encode">false</boolProp>
            <stringProp name="Argument.value">{x(body)}</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
            <boolProp name="HTTPArgument.use_equals">true</boolProp>
            <stringProp name="Argument.name"></stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>"""
    header = ""
    if token_var:
        header = f"""
      <elementProp name="HTTPsampler.HeaderManager" elementType="HeaderManager" guiclass="org.apache.jmeter.protocol.http.control.gui.HeaderPanel" testclass="org.apache.jmeter.protocol.http.control.HeaderManager" testname="Auth Header" enabled="true">
        <collectionProp name="HeaderManager.headers">
          <elementProp name="" elementType="Header">
            <stringProp name="Header.name">Authorization</stringProp>
            <stringProp name="Header.value">Bearer ${{{token_var}}}</stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>"""
    return f"""
    <HTTPSamplerProxy guiclass="org.apache.jmeter.protocol.http.control.gui.HttpTestSampleGui" testclass="org.apache.jmeter.protocol.http.sampler.HTTPSamplerProxy" testname="{name}" enabled="true">
      <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="org.apache.jmeter.protocol.http.control.gui.HTTPArgumentsPanel" testclass="org.apache.jmeter.config.Arguments" testname="用户参数" enabled="true">
        <collectionProp name="Arguments.arguments"/>
      </elementProp>{args}
      <stringProp name="HTTPSampler.domain"></stringProp>
      <stringProp name="HTTPSampler.port"></stringProp>
      <stringProp name="HTTPSampler.protocol"></stringProp>
      <stringProp name="HTTPSampler.path">{x(path)}</stringProp>
      <stringProp name="HTTPSampler.method">{method}</stringProp>
      <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
      <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
      <boolProp name="HTTPSampler.postBodyRaw">{ 'true' if body is not None else 'false' }</boolProp>
      <stringProp name="HTTPSampler.contentEncoding"></stringProp>{header}
    </HTTPSamplerProxy>"""


def regex(name, ref, pattern, template="$1$", match="1"):
    return f"""
      <RegexExtractor guiclass="org.apache.jmeter.extractor.gui.RegexExtractorGui" testclass="org.apache.jmeter.extractor.RegexExtractor" testname="{name}" enabled="true">
        <stringProp name="RegexExtractor.useHeaders">false</stringProp>
        <stringProp name="RegexExtractor.refname">{ref}</stringProp>
        <stringProp name="RegexExtractor.regex">{pattern}</stringProp>
        <stringProp name="RegexExtractor.template">{template}</stringProp>
        <stringProp name="RegexExtractor.default"></stringProp>
        <stringProp name="RegexExtractor.match_number">{match}</stringProp>
      </RegexExtractor>"""


def assert_code(name):
    return f"""
      <ResponseAssertion guiclass="org.apache.jmeter.assertions.gui.ResponseAssertionGui" testclass="org.apache.jmeter.assertions.ResponseAssertion" testname="{name}" enabled="true">
        <collectionProp name="AsserionsStringHistory"/>
        <stringProp name="Assertion.test_field">Assertion.response_code</stringProp>
        <intProp name="Assertion.test_type">8</intProp>
        <stringProp name="Assertion.test_string">200</stringProp>
      </ResponseAssertion>"""


# 唯一用户名（每线程 + 时间戳）
UID = '${__threadNum}_${__counter(,)}_${__time(,)}'

# 主链路各步骤（取样器 + 提取器 + 断言），用 hashTree 嵌套
STEPS = []

# 1) 注册卖家
STEPS.append(sampler("注册卖家", "/api/v1/auth/register", "POST",
                     '{"username":"s_' + UID + '","password":"${password}","nickname":"压测卖家"}') +
             regex("提取 sellerToken", "sellerToken", r'"accessToken":"([^"]+)"') +
             assert_code("断言 注册卖家 200"))
# 2) 登录卖家
STEPS.append(sampler("登录卖家", "/api/v1/auth/login", "POST",
                     '{"account":"s_' + UID + '","password":"${password}"}') +
             regex("提取 sellerToken2", "sellerToken", r'"accessToken":"([^"]+)"') +
             assert_code("断言 登录卖家 200"))
# 3) 发布商品
STEPS.append(sampler("发布商品", "/api/v1/products", "POST",
                     '{"title":"压测商品","categoryId":${catId},"conditionLevel":4,"price":99.0,"stock":100000,"description":"jmeter"}',
                     token_var="sellerToken") +
             regex("提取 productId", "productId", r'"productId":(\d+)') +
             assert_code("断言 发布商品 200"))
# 4) 注册买家
STEPS.append(sampler("注册买家", "/api/v1/auth/register", "POST",
                     '{"username":"b_' + UID + '","password":"${password}","nickname":"压测买家"}') +
             regex("提取 buyerToken", "buyerToken", r'"accessToken":"([^"]+)"') +
             assert_code("断言 注册买家 200"))
# 5) 登录买家
STEPS.append(sampler("登录买家", "/api/v1/auth/login", "POST",
                     '{"account":"b_' + UID + '","password":"${password}"}') +
             regex("提取 buyerToken2", "buyerToken", r'"accessToken":"([^"]+)"') +
             assert_code("断言 登录买家 200"))
# 6) 建地址
STEPS.append(sampler("建收货地址", "/api/v1/users/addresses", "POST",
                     '{"receiver":"张三","phone":"13800000000","province":"广东","city":"深圳","district":"南山","detail":"科技园1号","isDefault":1}',
                     token_var="buyerToken") +
             regex("提取 addrId", "addrId", r'"addressId":(\d+)') +
             assert_code("断言 建地址 200"))
# 7) 下单
STEPS.append(sampler("下单", "/api/v1/orders", "POST",
                     '{"addressId":${addrId},"productId":${productId},"quantity":1,"idempotencyKey":"lt_' + UID + '"}',
                     token_var="buyerToken") +
             regex("提取 orderId", "orderId", r'"orderId":(\d+)') +
             regex("提取 paymentNo", "paymentNo", r'"paymentNo":"([^"]+)"') +
             assert_code("断言 下单 200"))
# 8) 支付
STEPS.append(sampler("支付(sandbox)", "/api/v1/payments/${paymentNo}/pay", "POST", None, token_var="buyerToken") +
             assert_code("断言 支付 200"))
# 9) 卖家发货
STEPS.append(sampler("卖家发货", "/api/v1/orders/${orderId}/ship", "POST",
                     '{"company":"顺丰","trackingNo":"SF${__time(,)"}', token_var="sellerToken") +
             assert_code("断言 发货 200"))
# 10) 买家确认收货
STEPS.append(sampler("确认收货", "/api/v1/orders/${orderId}/confirm", "POST", None, token_var="buyerToken") +
             assert_code("断言 确认收货 200"))
# 11) 评价
STEPS.append(sampler("评价", "/api/v1/orders/${orderId}/reviews", "POST",
                     '{"rating":5,"content":"压测好评"}', token_var="buyerToken") +
             assert_code("断言 评价 200"))
# 12) 站内信
STEPS.append(sampler("站内信", "/api/v1/notifications", "GET", None, token_var="buyerToken") +
             assert_code("断言 站内信 200"))

STEPS_XML = "\n".join(STEPS)

# 浏览型请求（匿名，放进主线程组前面，低频探针）
BROWSE = (
    sampler("匿名-类目列表", "/api/v1/categories", "GET") +
    sampler("匿名-商品列表", "/api/v1/products?page=1&size=20", "GET") +
    sampler("匿名-搜索", "/api/v1/search?keyword=手机&page=1", "GET")
)

PLAN = f"""<?xml version="1.0" encoding="UTF-8"?>
<jmeterTestPlan version="1.2" properties="5.0" jmeter="5.6">
  <hashTree>
    <TestPlan guiclass="org.apache.jmeter.control.gui.TestPlanGui" testclass="org.apache.jmeter.control.TestPlan" testname="闲转 Retrade 全链路压测" enabled="true">
      <stringProp name="TestPlan.comments">k6 为主方案；本 JMeter 计划覆盖担保交易主链路</stringProp>
      <boolProp name="TestPlan.functional_mode">false</boolProp>
      <boolProp name="TestPlan.tearDown_on_shutdown">true</boolProp>
      <boolProp name="TestPlan.serialize_threadgroups">false</boolProp>
      <elementProp name="TestPlan.user_defined_variables" elementType="Arguments" guiclass="org.apache.jmeter.protocol.http.control.gui.HTTPArgumentsPanel" testclass="org.apache.jmeter.config.Arguments" testname="用户自定义变量" enabled="true">
        <collectionProp name="Arguments.arguments">
          <elementProp name="baseUrl" elementType="Argument">
            <stringProp name="Argument.name">baseUrl</stringProp>
            <stringProp name="Argument.value">${{__P(baseUrl,http://localhost:8081)}}</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
          <elementProp name="password" elementType="Argument">
            <stringProp name="Argument.name">password</stringProp>
            <stringProp name="Argument.value">${{__P(password,Test@123456)}}</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
          <elementProp name="catId" elementType="Argument">
            <stringProp name="Argument.name">catId</stringProp>
            <stringProp name="Argument.value">${{__P(catId,101)}}</stringProp>
            <stringProp name="Argument.metadata">=</stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>
      <stringProp name="TestPlan.user_define_classpath"></stringProp>
    </TestPlan>
    <hashTree>
      <ThreadGroup guiclass="org.apache.jmeter.threads.gui.ThreadGroupGui" testclass="org.apache.jmeter.threads.ThreadGroup" testname="全链路交易" enabled="true">
        <stringProp name="ThreadGroup.on_sample_error">continue</stringProp>
        <elementProp name="ThreadGroup.main_controller" elementType="LoopController" guiclass="org.apache.jmeter.control.gui.LoopControlPanel" testclass="org.apache.jmeter.control.LoopController" testname="循环控制器" enabled="true">
          <boolProp name="LoopController.continue_forever">false</boolProp>
          <stringProp name="LoopController.loops">${{__P(loop,10)}}</stringProp>
        </elementProp>
        <stringProp name="ThreadGroup.num_threads">${{__P(threads,20)}}</stringProp>
        <stringProp name="ThreadGroup.ramp_time">${{__P(rampup,60)}}</stringProp>
        <boolProp name="ThreadGroup.scheduler">false</boolProp>
        <stringProp name="ThreadGroup.duration"></stringProp>
        <stringProp name="ThreadGroup.delay"></stringProp>
        <boolProp name="ThreadGroup.same_user_on_next_iteration">true</boolProp>
      </ThreadGroup>
      <hashTree>
        <ConfigTestElement guiclass="org.apache.jmeter.config.gui.HttpDefaultsGui" testclass="org.apache.jmeter.protocol.http.config.HttpDefaults" testname="HTTP Request Defaults" enabled="true">
          <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="org.apache.jmeter.protocol.http.control.gui.HTTPArgumentsPanel" testclass="org.apache.jmeter.config.Arguments" testname="用户参数" enabled="true">
            <collectionProp name="Arguments.arguments"/>
          </elementProp>
          <stringProp name="HTTPSampler.domain"></stringProp>
          <stringProp name="HTTPSampler.port"></stringProp>
          <stringProp name="HTTPSampler.protocol"></stringProp>
          <stringProp name="HTTPSampler.path">${{baseUrl}}</stringProp>
          <stringProp name="HTTPSampler.concurrentPool">4</stringProp>
          <stringProp name="HTTPSampler.connect_timeout"></stringProp>
          <stringProp name="HTTPSampler.response_timeout"></stringProp>
        </ConfigTestElement>
        <hashTree/>
        <HeaderManager guiclass="org.apache.jmeter.protocol.http.control.gui.HeaderPanel" testclass="org.apache.jmeter.protocol.http.control.HeaderManager" testname="Content-Type JSON" enabled="true">
          <collectionProp name="HeaderManager.headers">
            <elementProp name="" elementType="Header">
              <stringProp name="Header.name">Content-Type</stringProp>
              <stringProp name="Header.value">application/json</stringProp>
            </elementProp>
          </collectionProp>
        </HeaderManager>
        <hashTree/>
{BROWSE}
        <hashTree/>
{STEPS_XML}
        <hashTree/>
        <ResultCollector guiclass="org.apache.jmeter.visualizers.ViewResultsFullVisualizer" testclass="org.apache.jmeter.reporters.ResultCollector" testname="查看结果树" enabled="true">
          <boolProp name="ResultCollector.error_logging">true</boolProp>
          <objProp>
            <name>saveConfig</name>
            <value class="SampleSaveConfiguration">
              <time>true</time><latency>true</latency><timestamp>true</timestamp>
              <success>true</success><label>true</label><code>true</code><message>true</message>
              <responseData>false</responseData><samplerData>false</samplerData>
            </value>
          </objProp>
          <stringProp name="filename"></stringProp>
        </ResultCollector>
        <hashTree/>
        <ResultCollector guiclass="org.apache.jmeter.visualizers.SummaryReport" testclass="org.apache.jmeter.reporters.ResultCollector" testname="汇总报告" enabled="true">
          <boolProp name="ResultCollector.error_logging">true</boolProp>
          <objProp>
            <name>saveConfig</name>
            <value class="SampleSaveConfiguration">
              <time>true</time><latency>true</latency><timestamp>true</timestamp>
              <success>true</success><label>true</label><code>true</code><message>true</message>
            </value>
          </objProp>
          <stringProp name="filename"></stringProp>
        </ResultCollector>
        <hashTree/>
      </hashTree>
    </hashTree>
  </hashTree>
</jmeterTestPlan>
"""

with open(OUT, "w", encoding="utf-8") as f:
    f.write(PLAN)

print("generated:", OUT, os.path.getsize(OUT), "bytes")
