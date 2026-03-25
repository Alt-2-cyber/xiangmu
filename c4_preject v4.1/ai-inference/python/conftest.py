"""
Pytest 配置文件

设置测试环境和共享 fixtures
"""

import sys
from pathlib import Path

# 添加项目根目录到 Python 路径
project_root = Path(__file__).parent
sys.path.insert(0, str(project_root))
